package id.viapps.clone;

import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import id.viapps.clone.core.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class ImportActivity extends AppCompatActivity {
  private static final AtomicBoolean BUSY = new AtomicBoolean();
  private File staging;
  private boolean acquired;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    TextView text = new TextView(this);
    text.setPadding(32, 96, 32, 32);
    text.setText(R.string.working);
    setContentView(text);
    if (!ProfileAdmin.owns(this)) {
      fail(getString(R.string.work_required));
      return;
    }
    if (!BUSY.compareAndSet(false, true)) {
      fail(getString(R.string.busy));
      return;
    }
    acquired = true;
    // Refuse unbounded URI lists. Never fetch network URLs or accept arbitrary filesystem paths.
    ArrayList<Uri> uris = new ArrayList<>();
    ClipData clip = getIntent().getClipData();
    if (clip != null) {
      if (clip.getItemCount() > 256) {
        fail("Too many files");
        return;
      }
      for (int i = 0; i < clip.getItemCount(); i++) uris.add(clip.getItemAt(i).getUri());
    } else if (getIntent().getData() != null) uris.add(getIntent().getData());
    if (uris.isEmpty()) {
      fail("No files selected");
      return;
    }
    worker.execute(() -> prepare(uris));
  }

  private void prepare(List<Uri> uris) {
    try {
      staging = new File(getCacheDir(), "import-" + UUID.randomUUID());
      if (!staging.mkdir()) throw new IOException("Cannot create staging directory");
      List<File> apks = new ArrayList<>();
      long total = 0;
      for (Uri uri : uris) {
        if (uri == null || !"content".equals(uri.getScheme()))
          throw new IOException("Only selected content documents are accepted");
        File source = new File(staging, "source-" + apks.size() + "-" + UUID.randomUUID());
        long budget = Math.min(ApkArchive.MAX_BYTES - total, staging.getUsableSpace() / 2);
        if (budget <= 0) throw new IOException("Not enough free storage");
        try (InputStream in = getContentResolver().openInputStream(uri);
            OutputStream out = new FileOutputStream(source)) {
          if (in == null) throw new IOException("Cannot open source");
          FilesIo.copy(in, out, budget);
        }
        File parts = new File(staging, "parts-" + UUID.randomUUID());
        if (!parts.mkdir()) throw new IOException("Cannot create staging directory");
        List<File> extracted = ApkArchive.unpack(source, parts, budget);
        for (File f : extracted) {
          total += f.length();
          if (total > ApkArchive.MAX_BYTES) throw new IOException("APK set too large");
        }
        apks.addAll(extracted);
      }
      List<ApkManifest> manifests = new ArrayList<>();
      for (File f : apks) manifests.add(ApkManifest.read(f));
      String pkg = ApkManifest.validateSet(manifests);
      if (pkg.equals(getPackageName()))
        throw new IOException("Update ViApps through Android's regular installer");
      runOnUiThread(
          () -> {
            if (isFinishing() || isDestroyed()) {
              cleanup();
              return;
            }
            new MaterialAlertDialogBuilder(this)
                .setTitle(pkg)
                .setMessage(getString(R.string.import_confirm) + "\n\n" + apks.size() + " APK")
                .setPositiveButton(
                    R.string.continue_action,
                    (d, w) ->
                        worker.execute(
                            () -> {
                              try {
                                Installer.install(this, apks, pkg);
                                cleanup();
                                runOnUiThread(this::finish);
                              } catch (Exception e) {
                                cleanup();
                                runOnUiThread(() -> fail(e.getMessage()));
                              }
                            }))
                .setNegativeButton(
                    R.string.cancel,
                    (d, w) -> {
                      cleanup();
                      finish();
                    })
                .setOnCancelListener(
                    d -> {
                      cleanup();
                      finish();
                    })
                .show();
          });
    } catch (Exception e) {
      cleanup();
      runOnUiThread(() -> fail(e.getMessage()));
    }
  }

  private void fail(String message) {
    if (isFinishing() || isDestroyed()) return;
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.error)
        .setMessage(message)
        .setPositiveButton(R.string.ok, (d, w) -> finish())
        .setOnCancelListener(d -> finish())
        .show();
  }

  private synchronized void cleanup() {
    if (staging != null) {
      FilesIo.remove(staging);
      staging = null;
    }
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    worker.execute(
        () -> {
          cleanup();
          if (acquired) BUSY.set(false);
        });
    worker.shutdown();
  }
}
