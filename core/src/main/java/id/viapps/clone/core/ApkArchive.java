package id.viapps.clone.core;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

/**
 * Streams untrusted APK containers into a private staging directory. No archive paths are used as
 * output paths.
 */
public final class ApkArchive {
  public static final long MAX_BYTES = 4L * 1024 * 1024 * 1024;
  public static final int MAX_ENTRIES = 4096;

  public static List<File> unpack(File source, File staging) throws IOException {
    return unpack(source, staging, MAX_BYTES);
  }

  public static List<File> unpack(File source, File staging, long maxBytes) throws IOException {
    if (!staging.isDirectory() || Objects.requireNonNull(staging.list()).length != 0)
      throw new IOException("Staging must be an empty directory");
    List<File> out = new ArrayList<>();
    try (ZipFile zip = new ZipFile(source)) {
      if (zip.getEntry("AndroidManifest.xml") != null) return Collections.singletonList(source);
      if (zip.size() > MAX_ENTRIES) throw new IOException("Too many archive entries");
      Set<String> names = new HashSet<>();
      List<ZipEntry> apks = new ArrayList<>();
      Enumeration<? extends ZipEntry> entries = zip.entries();
      while (entries.hasMoreElements()) {
        ZipEntry e = entries.nextElement();
        String n = e.getName();
        if (n.startsWith("/")
            || n.contains("\\")
            || Arrays.asList(n.split("/", -1)).contains("..")
            || !names.add(n)) throw new IOException("Unsafe or duplicate archive path");
        if (n.toLowerCase(Locale.ROOT).endsWith(".obb"))
          throw new IOException("XAPK expansion data requires the game's official installer");
        if (!e.isDirectory() && n.toLowerCase(Locale.ROOT).endsWith(".apk")) apks.add(e);
      }
      // Bundletool archives contain mutually exclusive device variants. Only a universal APK is
      // unambiguous here.
      if (zip.getEntry("toc.pb") != null) {
        ZipEntry universal = zip.getEntry("universal.apk");
        if (universal == null)
          throw new IOException(
              "Device-targeted APKS: export a device-specific split set or a universal APK");
        apks = Collections.singletonList(universal);
      }
      if (apks.isEmpty()) throw new IOException("Archive contains no APKs");
      long total = 0;
      byte[] buf = new byte[65536];
      for (ZipEntry e : apks) {
        if (e.getSize() > maxBytes - total) throw new IOException("Archive exceeds storage budget");
        File dest = new File(staging, "part-" + out.size() + ".apk");
        out.add(dest);
        try (InputStream in = zip.getInputStream(e);
            OutputStream os = Files.newOutputStream(dest.toPath())) {
          int n;
          while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > maxBytes) throw new IOException("Archive exceeds storage budget");
            os.write(buf, 0, n);
          }
        }
      }
      return out;
    } catch (IOException | RuntimeException ex) {
      for (File f : out) Files.deleteIfExists(f.toPath());
      throw ex;
    }
  }

  private ApkArchive() {}
}
