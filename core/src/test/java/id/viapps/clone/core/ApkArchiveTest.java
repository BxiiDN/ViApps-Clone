package id.viapps.clone.core;

import static org.junit.Assert.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class ApkArchiveTest {
  @Rule public TemporaryFolder tmp = new TemporaryFolder();

  private File zip(Map<String, byte[]> entries) throws Exception {
    File f = tmp.newFile();
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
      for (Map.Entry<String, byte[]> e : entries.entrySet()) {
        z.putNextEntry(new ZipEntry(e.getKey()));
        z.write(e.getValue());
        z.closeEntry();
      }
    }
    return f;
  }

  @Test
  public void passesStandaloneApkUnmodified() throws Exception {
    File f = zip(Map.of("AndroidManifest.xml", new byte[] {1}, "classes.dex", new byte[] {2}));
    assertEquals(f, ApkArchive.unpack(f, tmp.newFolder()).get(0));
  }

  @Test
  public void extractsSplitSetWithoutUsingEntryNames() throws Exception {
    File f = zip(Map.of("base.apk", new byte[] {1, 2}, "folder/split.apk", new byte[] {3}));
    File stage = tmp.newFolder();
    List<File> files = ApkArchive.unpack(f, stage);
    assertEquals(2, files.size());
    assertEquals(3, files.stream().mapToLong(File::length).sum());
    for (File part : files) assertEquals(stage, part.getParentFile());
  }

  @Test
  public void rejectsTraversal() throws Exception {
    File stage = tmp.newFolder();
    assertThrows(
        IOException.class,
        () -> ApkArchive.unpack(zip(Map.of("../escape.apk", new byte[] {1})), stage));
    assertEquals(0, stage.list().length);
  }

  @Test
  public void rejectsWindowsPaths() throws Exception {
    assertThrows(
        IOException.class,
        () -> ApkArchive.unpack(zip(Map.of("C:\\evil.apk", new byte[] {1})), tmp.newFolder()));
  }

  @Test
  public void rejectsAbsolutePaths() throws Exception {
    assertThrows(
        IOException.class,
        () -> ApkArchive.unpack(zip(Map.of("/evil.apk", new byte[] {1})), tmp.newFolder()));
  }

  @Test
  public void rejectsObbRatherThanLoseGameData() throws Exception {
    assertThrows(
        IOException.class,
        () ->
            ApkArchive.unpack(
                zip(Map.of("base.apk", new byte[] {1}, "Android/obb/game.obb", new byte[] {2})),
                tmp.newFolder()));
  }

  @Test
  public void rejectsAmbiguousBundletoolVariants() throws Exception {
    assertThrows(
        IOException.class,
        () ->
            ApkArchive.unpack(
                zip(Map.of("toc.pb", new byte[] {1}, "splits/base.apk", new byte[] {2})),
                tmp.newFolder()));
  }

  @Test
  public void selectsUniversalBundletoolApk() throws Exception {
    List<File> parts =
        ApkArchive.unpack(
            zip(
                Map.of(
                    "toc.pb",
                    new byte[] {1},
                    "universal.apk",
                    new byte[] {2},
                    "splits/base.apk",
                    new byte[] {3})),
            tmp.newFolder());
    assertEquals(1, parts.size());
    assertArrayEquals(new byte[] {2}, Files.readAllBytes(parts.get(0).toPath()));
  }

  @Test
  public void rejectsZipBombAndRemovesPartialFiles() throws Exception {
    File stage = tmp.newFolder();
    assertThrows(
        IOException.class,
        () -> ApkArchive.unpack(zip(Map.of("base.apk", new byte[1024 * 1024])), stage, 512));
    assertEquals(0, stage.list().length);
  }

  @Test
  public void rejectsEmptyArchive() throws Exception {
    assertThrows(
        IOException.class,
        () -> ApkArchive.unpack(zip(Map.of("manifest.json", new byte[] {1})), tmp.newFolder()));
  }

  @Test
  public void refusesDirtyStagingDirectory() throws Exception {
    File stage = tmp.newFolder();
    Files.write(new File(stage, "keep").toPath(), new byte[] {42});
    assertThrows(
        IOException.class, () -> ApkArchive.unpack(zip(Map.of("base.apk", new byte[] {1})), stage));
    assertArrayEquals(new byte[] {42}, Files.readAllBytes(new File(stage, "keep").toPath()));
  }

  @Test
  public void rejectsTruncatedZip() throws Exception {
    File f = tmp.newFile();
    Files.write(f.toPath(), new byte[] {80, 75, 3, 4});
    assertThrows(IOException.class, () -> ApkArchive.unpack(f, tmp.newFolder()));
  }
}
