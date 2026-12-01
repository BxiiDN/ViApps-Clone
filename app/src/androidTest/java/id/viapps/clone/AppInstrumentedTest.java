package id.viapps.clone;

import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

import android.content.*;
import android.content.pm.*;
import androidx.test.core.app.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import id.viapps.clone.core.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AppInstrumentedTest {
  @Test
  public void homeOpensAndSurvivesRecreation() {
    try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
      onView(withText(R.string.app_name)).check(matches(isDisplayed()));
      scenario.recreate();
      onView(withText(R.string.app_name)).check(matches(isDisplayed()));
    }
  }

  @Test
  public void configPersistsAndRejectsInvalidImport() throws Exception {
    Context c = ApplicationProvider.getApplicationContext();
    ConfigStore s = new ConfigStore(c);
    CloneConfig original = s.load();
    try {
      CloneConfig cfg = new CloneConfig();
      CloneConfig.Entry e = new CloneConfig.Entry();
      e.name = "Test work account";
      cfg.instances.put("id.viapps.fixture", e);
      s.save(cfg);
      assertEquals(e.name, new ConfigStore(c).load().instances.get("id.viapps.fixture").name);
      assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode("{\"schema\":99}"));
      assertEquals(e.name, s.load().instances.get("id.viapps.fixture").name);
    } finally {
      s.save(original);
    }
  }

  @Test
  public void realInstalledApkManifestParses() throws Exception {
    Context c = ApplicationProvider.getApplicationContext();
    ApkManifest m = ApkManifest.read(new File(c.getApplicationInfo().sourceDir));
    assertEquals(c.getPackageName(), m.packageName);
    assertEquals(1, m.version);
    assertEquals("", m.split);
  }

  @Test
  public void installedApkExportPreservesBytes() throws Exception {
    Context c = ApplicationProvider.getApplicationContext();
    File archive = FilesIo.archive(c, c.getPackageName());
    File stage = new File(c.getCacheDir(), "test-" + UUID.randomUUID());
    assertTrue(stage.mkdir());
    try {
      List<File> parts = ApkArchive.unpack(archive, stage);
      assertEquals(1, parts.size());
      assertEquals(new File(c.getApplicationInfo().sourceDir).length(), parts.get(0).length());
      assertEquals(c.getPackageName(), ApkManifest.read(parts.get(0)).packageName);
    } finally {
      FilesIo.remove(stage);
      FilesIo.remove(archive);
    }
  }

  @Test
  public void refusesInstallingIntoPersonalProfile() throws Exception {
    Context c = ApplicationProvider.getApplicationContext();
    if (!ProfileAdmin.owns(c))
      assertThrows(
          SecurityException.class,
          () ->
              Installer.install(
                  c, List.of(new File(c.getApplicationInfo().sourceDir)), c.getPackageName()));
  }

  @Test
  public void appHasNoNetworkOrBillingPermission() throws Exception {
    Context c = ApplicationProvider.getApplicationContext();
    String[] perms =
        c.getPackageManager()
            .getPackageInfo(c.getPackageName(), PackageManager.GET_PERMISSIONS)
            .requestedPermissions;
    List<String> list = Arrays.asList(perms);
    assertFalse(list.contains("android.permission.INTERNET"));
    assertFalse(list.contains("com.android.vending.BILLING"));
  }
}
