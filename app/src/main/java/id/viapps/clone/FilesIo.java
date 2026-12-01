package id.viapps.clone;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.zip.*;

final class FilesIo {
  static void copy(InputStream in, OutputStream out, long limit) throws IOException {
    byte[] b = new byte[65536];
    long total = 0;
    int n;
    while ((n = in.read(b)) != -1) {
      total += n;
      if (total > limit) throw new IOException("File exceeds size limit");
      out.write(b, 0, n);
    }
  }

  static void remove(File f) {
    if (f.isDirectory()) {
      File[] fs = f.listFiles();
      if (fs != null) for (File c : fs) remove(c);
    }
    if (f.exists() && !f.delete()) android.util.Log.w("ViApps", "Unable to remove staging file");
  }

  static void pruneStaging(Context c) {
    long cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000;
    File[] roots = c.getCacheDir().listFiles();
    if (roots == null) return;
    for (File root : roots) {
      if (root.getName().startsWith("import-") && root.lastModified() < cutoff) remove(root);
      if (root.getName().equals("transfer")) {
        File[] transfers = root.listFiles();
        if (transfers != null) for (File f : transfers) if (f.lastModified() < cutoff) remove(f);
      }
    }
  }

  static File archive(Context c, String pkg) throws Exception {
    pruneStaging(c);
    android.content.pm.ApplicationInfo info = c.getPackageManager().getApplicationInfo(pkg, 0);
    File dir = new File(c.getCacheDir(), "transfer");
    if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create transfer directory");
    List<String> paths = new ArrayList<>();
    paths.add(info.sourceDir);
    if (info.splitSourceDirs != null) Collections.addAll(paths, info.splitSourceDirs);
    long bytes = 0;
    for (String path : paths) bytes += new File(path).length();
    if (bytes > id.viapps.clone.core.ApkArchive.MAX_BYTES || bytes + 32L * 1024 * 1024 > dir.getUsableSpace())
      throw new IOException("Not enough storage for this APK set");
    File out = File.createTempFile("clone-", ".apks", dir);
    try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out))) {
      zip.setLevel(0); // APKs are already compressed. Avoid a second CPU-intensive compression pass.
      int index = 0;
      for (String path : paths) {
        zip.putNextEntry(new ZipEntry(index++ == 0 ? "base.apk" : "split-" + index + ".apk"));
        try (InputStream in = new FileInputStream(path)) {
          copy(in, zip, 4L * 1024 * 1024 * 1024);
        }
        zip.closeEntry();
      }
    } catch (Exception e) {
      remove(out);
      throw e;
    }
    return out;
  }

  static String readText(Context c, Uri uri) throws IOException {
    try (InputStream in = c.getContentResolver().openInputStream(uri);
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      if (in == null) throw new IOException("Cannot open document");
      copy(in, out, 1024 * 1024);
      return out.toString("UTF-8");
    }
  }
}
