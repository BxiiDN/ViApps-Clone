package id.viapps.clone.core;

import com.google.gson.*;
import java.util.*;

/**
 * Portable user preferences only. Never contains app private data, login tokens, or permissions.
 */
public final class CloneConfig {
  public int schema = 1;
  public String theme = "system", language = "system", sort = "name";
  public Map<String, Entry> instances = new TreeMap<>();

  public static final class Entry {
    public String name = "", group = "", color = "blue";
  }

  public static CloneConfig decode(String json) {
    if (json == null || json.length() > 1024 * 1024)
      throw new IllegalArgumentException("Configuration too large");
    int depth = 0;
    boolean quoted = false, escaped = false;
    for (int i = 0; i < json.length(); i++) {
      char ch = json.charAt(i);
      if (quoted) {
        if (escaped) escaped = false;
        else if (ch == '\\') escaped = true;
        else if (ch == '"') quoted = false;
      } else if (ch == '"') quoted = true;
      else if (ch == '{' || ch == '[') {
        if (++depth > 16) throw new IllegalArgumentException("Configuration nesting too deep");
      } else if (ch == '}' || ch == ']') depth--;
    }
    CloneConfig c = new Gson().fromJson(json, CloneConfig.class);
    if (c == null
        || c.schema != 1
        || c.instances == null
        || c.instances.size() > 2000
        || !Arrays.asList("system", "light", "dark").contains(c.theme)
        || !Arrays.asList("system", "en", "in").contains(c.language)
        || !Arrays.asList("name", "group", "recent").contains(c.sort))
      throw new IllegalArgumentException("Unsupported configuration");
    for (Map.Entry<String, Entry> item : c.instances.entrySet()) {
      Entry e = item.getValue();
      if (!item.getKey().matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
          || e == null
          || e.name == null
          || e.group == null
          || e.name.length() > 100
          || e.group.length() > 60
          || !Arrays.asList("blue", "green", "violet").contains(e.color))
        throw new IllegalArgumentException("Invalid instance configuration");
    }
    return c;
  }

  public String encode() {
    return new GsonBuilder().setPrettyPrinting().create().toJson(this);
  }
}
