package id.viapps.clone.core;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;

/** Minimal bounded binary XML reader, only reads root manifest identity. Does not modify APKs. */
public final class ApkManifest {
  public final String packageName, split;
  public final long version;

  public ApkManifest(String p, String s, long v) {
    packageName = p;
    split = s;
    version = v;
  }

  public static ApkManifest read(File apk) throws IOException {
    try (ZipFile z = new ZipFile(apk)) {
      ZipEntry e = z.getEntry("AndroidManifest.xml");
      if (e == null || e.getSize() > 4 * 1024 * 1024)
        throw new IOException("Missing or oversized manifest");
      try (InputStream in = z.getInputStream(e)) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
          if (out.size() + n > 4 * 1024 * 1024) throw new IOException("Manifest too large");
          out.write(buf, 0, n);
        }
        return parse(out.toByteArray());
      }
    }
  }

  public static ApkManifest parse(byte[] bytes) throws IOException {
    try {
      ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
      if (bytes.length < 8 || u16(b, 0) != 3 || b.getInt(4) != bytes.length)
        throw new IOException("Invalid binary manifest");
      List<String> strings = null;
      for (int pos = u16(b, 2); pos < bytes.length; ) {
        int type = u16(b, pos), header = u16(b, pos + 2), size = b.getInt(pos + 4);
        if (header < 8 || size < header || size > bytes.length - pos)
          throw new IOException("Invalid XML chunk");
        if (type == 1) {
          if (header < 28) throw new IOException("Invalid string pool");
          int count = b.getInt(pos + 8), flags = b.getInt(pos + 16), start = b.getInt(pos + 20);
          if (count < 0
              || count > 100000
              || (long) header + count * 4 > size
              || start < header
              || start > size) throw new IOException("Invalid string table");
          strings = new ArrayList<>();
          for (int i = 0; i < count; i++) {
            int offset = b.getInt(pos + header + i * 4);
            long at = (long) pos + start + offset;
            if (offset < 0 || at >= pos + size) throw new IOException("Invalid string offset");
            strings.add(readString(b, (int) at, pos + size, (flags & 256) != 0));
          }
        } else if (type == 0x102) {
          if (strings == null || header < 16 || size < header + 20)
            throw new IOException("Invalid XML element");
          int ext = pos + header;
          if ("manifest".equals(str(strings, b.getInt(ext + 4)))) {
            int offset = u16(b, ext + 8), width = u16(b, ext + 10), count = u16(b, ext + 12);
            if (offset < 20 || width < 20 || (long) header + offset + (long) count * width > size)
              throw new IOException("Invalid attributes");
            String pkg = null, split = "";
            long low = 0, high = 0;
            for (int i = 0; i < count; i++) {
              int a = ext + offset + i * width;
              String name = str(strings, b.getInt(a + 4));
              int raw = b.getInt(a + 8), kind = b.get(a + 15) & 255, value = b.getInt(a + 16);
              String text = raw >= 0 ? str(strings, raw) : kind == 3 ? str(strings, value) : null;
              if ("package".equals(name)) pkg = text;
              else if ("split".equals(name)) split = text == null ? "" : text;
              else if ("versionCode".equals(name)) low = number(kind, value, text);
              else if ("versionCodeMajor".equals(name)) high = number(kind, value, text);
            }
            if (pkg == null || !pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+"))
              throw new IOException("Invalid package name");
            return new ApkManifest(pkg, split, (high << 32) | (low & 0xffffffffL));
          }
        }
        pos += size;
      }
      throw new IOException("Manifest root not found");
    } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
      throw new IOException("Malformed binary manifest", e);
    }
  }

  private static long number(int kind, int value, String text) throws IOException {
    if (kind == 16 || kind == 17) return value & 0xffffffffL;
    try {
      return Long.decode(text);
    } catch (Exception ex) {
      throw new IOException("Invalid version", ex);
    }
  }

  private static int u16(ByteBuffer b, int p) {
    return b.getShort(p) & 65535;
  }

  private static String str(List<String> s, int i) throws IOException {
    if (i < 0 || i >= s.size()) throw new IOException("Bad string reference");
    return s.get(i);
  }

  private static String readString(ByteBuffer b, int p, int end, boolean utf8) throws IOException {
    int[] cursor = {p};
    if (utf8) {
      length8(b, cursor, end);
      int len = length8(b, cursor, end);
      if (len < 0 || len > end - cursor[0] - 1 || b.get(cursor[0] + len) != 0)
        throw new IOException("Bad UTF8 string");
      byte[] a = new byte[len];
      b.duplicate().position(cursor[0]).get(a);
      return new String(a, StandardCharsets.UTF_8);
    }
    int len = length16(b, cursor, end);
    if (len < 0 || (long) len * 2 > end - cursor[0] - 2 || b.getShort(cursor[0] + len * 2) != 0)
      throw new IOException("Bad UTF16 string");
    byte[] a = new byte[len * 2];
    b.duplicate().position(cursor[0]).get(a);
    return new String(a, StandardCharsets.UTF_16LE);
  }

  private static int length8(ByteBuffer b, int[] c, int end) throws IOException {
    if (c[0] >= end) throw new IOException("Truncated length");
    int n = b.get(c[0]++) & 255;
    if ((n & 128) == 0) return n;
    if (c[0] >= end) throw new IOException("Truncated length");
    return ((n & 127) << 8) | (b.get(c[0]++) & 255);
  }

  private static int length16(ByteBuffer b, int[] c, int end) throws IOException {
    if (c[0] + 2 > end) throw new IOException("Truncated length");
    int n = u16(b, c[0]);
    c[0] += 2;
    if ((n & 32768) == 0) return n;
    if (c[0] + 2 > end) throw new IOException("Truncated length");
    int v = u16(b, c[0]);
    c[0] += 2;
    return ((n & 32767) << 16) | v;
  }

  public static String validateSet(List<ApkManifest> set) throws IOException {
    if (set.isEmpty()) throw new IOException("No APK selected");
    String pkg = set.get(0).packageName;
    long version = set.get(0).version;
    Set<String> splits = new HashSet<>();
    int base = 0;
    for (ApkManifest m : set) {
      if (!pkg.equals(m.packageName) || version != m.version)
        throw new IOException("APKs belong to different packages or versions");
      if (!splits.add(m.split)) throw new IOException("Duplicate APK split");
      if (m.split.isEmpty()) base++;
    }
    if (base != 1) throw new IOException("Select exactly one base APK and its matching splits");
    return pkg;
  }
}
