package id.viapps.clone;

import android.content.Context;
import android.util.AtomicFile;
import id.viapps.clone.core.CloneConfig;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class ConfigStore {
  private final AtomicFile file;

  public ConfigStore(Context c) {
    file = new AtomicFile(new File(c.getFilesDir(), "configuration.json"));
  }

  public synchronized CloneConfig load() {
    try {
      return CloneConfig.decode(new String(file.readFully(), StandardCharsets.UTF_8));
    } catch (FileNotFoundException e) {
      return new CloneConfig();
    } catch (Exception e) {
      throw new IllegalStateException("Configuration could not be read", e);
    }
  }

  public synchronized void save(CloneConfig c) throws IOException {
    CloneConfig.decode(c.encode());
    FileOutputStream out = file.startWrite();
    try {
      out.write(c.encode().getBytes(StandardCharsets.UTF_8));
      file.finishWrite(out);
    } catch (Exception e) {
      file.failWrite(out);
      throw new IOException("Configuration could not be saved", e);
    }
  }
}
