package id.viapps.clone.core;

import static org.junit.Assert.*;

import org.junit.Test;

public class ConfigTest {
 @Test public void rejectsExcessiveNesting() { assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode("[".repeat(20000) + "0" + "]".repeat(20000))); }

  @Test
  public void roundTripsIndependentNames() {
    CloneConfig c = new CloneConfig();
    CloneConfig.Entry a = new CloneConfig.Entry();
    a.name = "Chat personal";
    a.group = "Social";
    c.instances.put("org.example.chat", a);
    CloneConfig restored = CloneConfig.decode(c.encode());
    assertEquals("Chat personal", restored.instances.get("org.example.chat").name);
    restored.instances.get("org.example.chat").name = "Other";
    assertEquals("Chat personal", c.instances.get("org.example.chat").name);
  }

  @Test
  public void rejectsNewSchema() {
    assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode("{\"schema\":2}"));
  }

  @Test
  public void rejectsNull() {
    assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode("null"));
  }

  @Test
  public void rejectsInvalidPackage() {
    CloneConfig c = new CloneConfig();
    c.instances.put("../../secret", new CloneConfig.Entry());
    assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode(c.encode()));
  }

  @Test
  public void rejectsInvalidPreference() {
    assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode("{\"theme\":\"paid\"}"));
  }

  @Test
  public void rejectsOversizedImport() {
    assertThrows(
        IllegalArgumentException.class, () -> CloneConfig.decode("x".repeat(1024 * 1024 + 1)));
  }

  @Test
  public void rejectsTooLongName() {
    CloneConfig c = new CloneConfig();
    CloneConfig.Entry e = new CloneConfig.Entry();
    e.name = "x".repeat(101);
    c.instances.put("com.example.app", e);
    assertThrows(IllegalArgumentException.class, () -> CloneConfig.decode(c.encode()));
  }

  @Test
  public void exportsNoPrivateCredentials() {
    assertFalse(new CloneConfig().encode().contains("token"));
    assertFalse(new CloneConfig().encode().contains("password"));
  }
}
