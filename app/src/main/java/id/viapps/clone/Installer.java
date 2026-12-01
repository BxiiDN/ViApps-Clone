package id.viapps.clone;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.*;
import java.util.*;

final class Installer {
  static int install(Context c, List<File> files, String pkg) throws IOException {
    if (!ProfileAdmin.owns(c))
      throw new SecurityException("Installation is restricted to the ViApps work profile");
    PackageInstaller pi = c.getPackageManager().getPackageInstaller();
    PackageInstaller.SessionParams params =
        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    params.setAppPackageName(pkg);
    if (Build.VERSION.SDK_INT >= 31)
      params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
    int id = pi.createSession(params);
    boolean committed = false;
    try (PackageInstaller.Session s = pi.openSession(id)) {
      int i = 0;
      for (File f : files) {
        try (InputStream in = new FileInputStream(f);
            OutputStream out = s.openWrite("part" + (i++) + ".apk", 0, f.length())) {
          FilesIo.copy(in, out, 4L * 1024 * 1024 * 1024);
          s.fsync(out);
        }
      }
      Intent result =
          new Intent(c, InstallResultActivity.class)
              .setAction("id.viapps.clone.INSTALL_RESULT." + id)
              .putExtra("expectedPackage", pkg);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT;
      if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
      c.getSharedPreferences("install", 0)
          .edit()
          .putString("status", "pending")
          .putInt("session", id)
          .apply();
      android.os.Bundle options = null;
      if (Build.VERSION.SDK_INT >= 35) {
        // Only Android's installer receives this explicit, session-scoped token.
        // It must be able to show consent after the importing activity finishes.
        options = ActivityOptions.makeBasic()
            .setPendingIntentCreatorBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle();
      }
      s.commit(PendingIntent.getActivity(c, id, result, flags, options).getIntentSender());
      committed = true;
      return id;
    } finally {
      if (!committed) pi.abandonSession(id);
    }
  }
}
