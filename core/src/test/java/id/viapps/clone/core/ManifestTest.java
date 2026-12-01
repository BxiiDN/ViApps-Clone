package id.viapps.clone.core;

import static org.junit.Assert.*;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import org.junit.Test;

public class ManifestTest {
  @Test
  public void validatesBaseAndSplits() throws Exception {
    assertEquals(
        "com.example.app",
        ApkManifest.validateSet(
            Arrays.asList(m("", 1), m("config.en", 1), m("config.arm64_v8a", 1))));
  }

  @Test
  public void rejectsMissingBase() {
    assertThrows(IOException.class, () -> ApkManifest.validateSet(List.of(m("config.en", 1))));
  }

  @Test
  public void rejectsDuplicateBase() {
    assertThrows(IOException.class, () -> ApkManifest.validateSet(List.of(m("", 1), m("", 1))));
  }

  @Test
  public void rejectsDuplicateSplit() {
    assertThrows(
        IOException.class,
        () -> ApkManifest.validateSet(List.of(m("", 1), m("config.en", 1), m("config.en", 1))));
  }

  @Test
  public void rejectsMixedVersions() {
    assertThrows(
        IOException.class, () -> ApkManifest.validateSet(List.of(m("", 1), m("config.en", 2))));
  }

  @Test
  public void rejectsMixedPackages() {
    assertThrows(
        IOException.class,
        () ->
            ApkManifest.validateSet(
                List.of(m("", 1), new ApkManifest("com.other.app", "config.en", 1))));
  }

  @Test
  public void readsBinaryRootManifest() throws Exception {
    ApkManifest m = ApkManifest.parse(binary());
    assertEquals("com.example.app", m.packageName);
    assertEquals("", m.split);
    assertEquals(42, m.version);
  }

  @Test
  public void rejectsInvalidStringIndex() {
    byte[] b = binary();
    ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).putInt(b.length - 32, 999999);
    assertThrows(IOException.class, () -> ApkManifest.parse(b));
  }

  @Test
  public void rejectsAllTruncations() {
    byte[] b = binary();
    for (int i = 0; i < b.length; i++) {
      byte[] cut = Arrays.copyOf(b, i);
      assertThrows(IOException.class, () -> ApkManifest.parse(cut));
    }
  }

  @Test
  public void fuzzDoesNotEscapeAsUncheckedException() throws Exception {
    Random r = new Random(926);
    for (int i = 0; i < 5000; i++) {
      byte[] b = new byte[r.nextInt(512)];
      r.nextBytes(b);
      try {
        ApkManifest.parse(b);
        fail("Random input accepted");
      } catch (IOException expected) {
      }
    }
  }

  @Test
  public void mutatedManifestNeverCrashesParser() throws Exception {
    Random r = new Random(17);
    for (int i = 0; i < 2000; i++) {
      byte[] b = binary();
      b[r.nextInt(b.length)] = (byte) r.nextInt(256);
      try {
        ApkManifest.parse(b);
      } catch (IOException expected) {
      }
    }
  }

  private ApkManifest m(String split, long v) {
    return new ApkManifest("com.example.app", split, v);
  }

  static byte[] binary() {
    String[] ss = {"manifest", "package", "com.example.app", "versionCode"};
    ByteArrayOutputStream data = new ByteArrayOutputStream();
    int[] offsets = new int[ss.length];
    for (int i = 0; i < ss.length; i++) {
      offsets[i] = data.size();
      byte[] s = ss[i].getBytes(StandardCharsets.UTF_8);
      data.write(s.length);
      data.write(s.length);
      data.writeBytes(s);
      data.write(0);
    }
    while (data.size() % 4 != 0) data.write(0);
    int pool = 28 + ss.length * 4 + data.size(), element = 16 + 20 + 40;
    ByteBuffer b = ByteBuffer.allocate(8 + pool + element).order(ByteOrder.LITTLE_ENDIAN);
    b.putShort((short) 3).putShort((short) 8).putInt(b.capacity());
    b.putShort((short) 1)
        .putShort((short) 28)
        .putInt(pool)
        .putInt(ss.length)
        .putInt(0)
        .putInt(256)
        .putInt(28 + ss.length * 4)
        .putInt(0);
    for (int o : offsets) b.putInt(o);
    b.put(data.toByteArray());
    b.putShort((short) 0x102)
        .putShort((short) 16)
        .putInt(element)
        .putInt(1)
        .putInt(-1)
        .putInt(-1)
        .putInt(0)
        .putShort((short) 20)
        .putShort((short) 20)
        .putShort((short) 2)
        .putShort((short) 0)
        .putShort((short) 0)
        .putShort((short) 0);
    b.putInt(-1).putInt(1).putInt(2).putShort((short) 8).put((byte) 0).put((byte) 3).putInt(2);
    b.putInt(-1).putInt(3).putInt(-1).putShort((short) 8).put((byte) 0).put((byte) 16).putInt(42);
    return b.array();
  }
}
