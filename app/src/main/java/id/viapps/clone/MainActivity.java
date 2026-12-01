package id.viapps.clone;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.activity.result.*;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.*;
import androidx.core.content.FileProvider;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.*;
import androidx.recyclerview.widget.*;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import id.viapps.clone.core.CloneConfig;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;

public class MainActivity extends AppCompatActivity {
  private ConfigStore store;
  private CloneConfig config;
  private final ExecutorService io = Executors.newSingleThreadExecutor();
  private final List<ApplicationInfo> all = new ArrayList<>(), shown = new ArrayList<>();
  private final Map<String, Long> installedAt = new HashMap<>();
  private RecyclerView list;
  private TextView empty;
  private AppsAdapter adapter;
  private String query = "", iconPackage, exportPackage;
  private boolean work;
  private int loadGeneration;
  private final ActivityResultLauncher<Intent> provision = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
    if (result.getResultCode() == RESULT_OK) recreate();
  });
  private final ActivityResultLauncher<Intent> picker =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          r -> {
            if (r.getResultCode() == RESULT_OK && r.getData() != null) {
              Intent next = work ? new Intent(this, ImportActivity.class) : new Intent("id.viapps.clone.IMPORT");
              next.setDataAndType(r.getData().getData(), "application/zip");
              next.setClipData(r.getData().getClipData());
              next.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
              try {
                if (!work) routeToWork(next);
                safeStart(next);
              } catch (Exception e) {
                error(e);
              }
            }
          });
  private final ActivityResultLauncher<String> exportConfig =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument("application/json"),
          uri -> {
            if (uri != null)
              background(
                  () -> {
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                      if (out == null) throw new IOException("Cannot write document");
                      out.write(config.encode().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                    return getString(R.string.updated);
                  });
          });
  private final ActivityResultLauncher<String[]> importConfig =
      registerForActivityResult(
          new ActivityResultContracts.OpenDocument(),
          uri -> {
            if (uri != null)
              new MaterialAlertDialogBuilder(this)
                  .setTitle(R.string.import_config)
                  .setMessage(R.string.config_info)
                  .setPositiveButton(
                      R.string.continue_action,
                      (d, w) ->
                          background(
                              () -> {
                                CloneConfig next = CloneConfig.decode(FilesIo.readText(this, uri));
                                store.save(next);
                                runOnUiThread(
                                    () -> {
                                      config = next;
                                      applyPreferences();
                                      recreate();
                                    });
                                return getString(R.string.updated);
                              }))
                  .setNegativeButton(R.string.cancel, null)
                  .show();
          });
  private final ActivityResultLauncher<String> exportApks =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument("application/zip"),
          uri -> {
            String pkg = exportPackage;
            if (uri != null && pkg != null)
              background(
                  () -> {
                    File f = FilesIo.archive(this, pkg);
                    try (InputStream in = new FileInputStream(f);
                        OutputStream out = getContentResolver().openOutputStream(uri)) {
                      if (out == null) throw new IOException("Cannot write document");
                      FilesIo.copy(in, out, 4L * 1024 * 1024 * 1024);
                    } finally {
                      FilesIo.remove(f);
                    }
                    return getString(R.string.done);
                  });
          });
  private final ActivityResultLauncher<String[]> iconPicker =
      registerForActivityResult(
          new ActivityResultContracts.OpenDocument(),
          uri -> {
            String pkg = iconPackage;
            if (uri != null && pkg != null)
              background(
                  () -> {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    try (InputStream in = getContentResolver().openInputStream(uri)) {
                      BitmapFactory.decodeStream(in, null, bounds);
                    }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
                      throw new IOException("Invalid image");
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize =
                        Math.max(1, Math.max(bounds.outWidth, bounds.outHeight) / 128);
                    Bitmap bitmap;
                    try (InputStream in = getContentResolver().openInputStream(uri)) {
                      bitmap = BitmapFactory.decodeStream(in, null, options);
                    }
                    if (bitmap == null) throw new IOException("Invalid image");
                    File dir = new File(getFilesDir(), "icons");
                    if (!dir.exists() && !dir.mkdir()) throw new IOException("Cannot store icon");
                    try (OutputStream out = new FileOutputStream(new File(dir, pkg + ".png"))) {
                      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    bitmap.recycle();
                    runOnUiThread(() -> adapter.notifyDataSetChanged());
                    return getString(R.string.done);
                  });
          });

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    store = new ConfigStore(this);
    try {
      config = store.load();
    } catch (Exception e) {
      config = new CloneConfig();
      error(e);
    }
    applyPreferences();
    work = ProfileAdmin.owns(this);
    if (work) ProfileAdmin.updateRouting(this);
    io.execute(() -> FilesIo.pruneStaging(getApplicationContext()));
    if (b != null) {
      iconPackage = b.getString("iconPackage");
      exportPackage = b.getString("exportPackage");
    }
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setFocusableInTouchMode(true);
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, insets) -> {
          androidx.core.graphics.Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPadding(i.left, i.top, i.right, i.bottom);
          return insets;
        });
    setContentView(root);
    MaterialToolbar bar = new MaterialToolbar(this);
    bar.setTitle(R.string.app_name);
    bar.setSubtitle(work ? R.string.work : R.string.personal);
    bar.getMenu().add(0, 1, 0, R.string.sort).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
    bar.getMenu().add(0, 2, 1, R.string.settings).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
    bar.setOnMenuItemClickListener(
        item -> {
          if (item.getItemId() == 1) sortDialog();
          else settings();
          return true;
        });
    root.addView(bar);
    LinearLayout intro = new LinearLayout(this);
    intro.setOrientation(LinearLayout.VERTICAL);
    intro.setPadding(dp(20), 0, dp(20), dp(12));
    TextView hint = new TextView(this);
    hint.setText(R.string.profile_info);
    hint.setTextSize(15);
    intro.addView(hint);
    if (!work) {
      MaterialButton setup = new MaterialButton(this);
      setup.setText(hasTarget() ? R.string.switch_profile : R.string.setup);
      setup.setOnClickListener(
          v -> {
            if (hasTarget()) switchProfile();
            else setup();
          });
      intro.addView(setup);
    }
    root.addView(intro);
    EditText search = new EditText(this);
    search.setSingleLine(true);
    search.setHint(R.string.search);
    search.setTextSize(15);
    search.setPadding(dp(20), dp(10), dp(20), dp(10));
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int c, int f) {}

          public void onTextChanged(CharSequence s, int a, int before, int count) {
            query = s.toString();
            filter();
          }

          public void afterTextChanged(Editable e) {}
        });
    root.addView(search);
    FrameLayout content = new FrameLayout(this);
    root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    list = new RecyclerView(this);
    list.setClipToPadding(false);
    list.setPadding(dp(12), dp(8), dp(12), dp(88));
    list.setLayoutManager(new GridLayoutManager(this, columns()));
    adapter = new AppsAdapter();
    list.setAdapter(adapter);
    content.addView(list, new FrameLayout.LayoutParams(-1, -1));
    empty = new TextView(this);
    empty.setText(R.string.empty);
    empty.setGravity(Gravity.CENTER);
    empty.setPadding(dp(32), dp(24), dp(32), dp(24));
    content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
    {
      ExtendedFloatingActionButton add = new ExtendedFloatingActionButton(this);
      add.setText(R.string.add);
      add.setOnClickListener(v -> pickApks());
      FrameLayout.LayoutParams fp =
          new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
      fp.setMargins(dp(20), dp(20), dp(20), dp(20));
      content.addView(add, fp);
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putString("iconPackage", iconPackage);
    b.putString("exportPackage", exportPackage);
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (adapter != null) reload();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    io.shutdown();
  }

  private void applyPreferences() {
    AppCompatDelegate.setDefaultNightMode(
        "dark".equals(config.theme)
            ? AppCompatDelegate.MODE_NIGHT_YES
            : "light".equals(config.theme)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    AppCompatDelegate.setApplicationLocales(
        LocaleListCompat.forLanguageTags("system".equals(config.language) ? "" : config.language));
  }

  private int dp(int x) {
    return (int) (x * getResources().getDisplayMetrics().density + 0.5f);
  }

  private int columns() {
    return getResources().getConfiguration().screenWidthDp >= 840
        ? 3
        : getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
  }

  private String label(ApplicationInfo a) {
    CloneConfig.Entry e = config.instances.get(a.packageName);
    return e != null && !e.name.isEmpty() ? e.name : a.loadLabel(getPackageManager()).toString();
  }

  private String group(String pkg) {
    CloneConfig.Entry e = config.instances.get(pkg);
    return e == null ? "" : e.group;
  }

  private void reload() {
    int generation = ++loadGeneration;
    io.execute(
        () -> {
          List<ApplicationInfo> apps =
              getPackageManager().getInstalledApplications(0).stream()
                  .filter(
                      a ->
                          !a.packageName.equals(getPackageName())
                              && ((a.flags & ApplicationInfo.FLAG_SYSTEM) == 0))
                  .collect(Collectors.toList());
          Map<String, Long> times = new HashMap<>();
          for (ApplicationInfo a : apps)
            try {
              times.put(
                  a.packageName,
                  getPackageManager().getPackageInfo(a.packageName, 0).firstInstallTime);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
          runOnUiThread(
              () -> {
                if (isDestroyed() || generation != loadGeneration) return;
                all.clear();
                all.addAll(apps);
                installedAt.clear();
                installedAt.putAll(times);
                filter();
              });
        });
  }

  private void filter() {
    if (adapter == null) return;
    shown.clear();
    String q = query.toLowerCase(Locale.ROOT);
    for (ApplicationInfo a : all)
      if ((label(a) + " " + a.packageName + " " + group(a.packageName))
          .toLowerCase(Locale.ROOT)
          .contains(q)) shown.add(a);
    Comparator<ApplicationInfo> cmp = Comparator.comparing(a -> label(a).toLowerCase(Locale.ROOT));
    if ("group".equals(config.sort))
      cmp =
          Comparator.comparing((ApplicationInfo a) -> group(a.packageName).toLowerCase(Locale.ROOT))
              .thenComparing(cmp);
    else if ("recent".equals(config.sort))
      cmp =
          Comparator.comparingLong(
                  (ApplicationInfo a) -> installedAt.getOrDefault(a.packageName, 0L))
              .reversed()
              .thenComparing(cmp);
    shown.sort(cmp);
    adapter.notifyDataSetChanged();
    empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
  }

  private boolean hasTarget() {
    for (UserHandle u : getSystemService(UserManager.class).getUserProfiles())
      if (!u.equals(android.os.Process.myUserHandle())
          && !getSystemService(LauncherApps.class).getActivityList(getPackageName(), u).isEmpty())
        return true;
    return false;
  }

  private void switchProfile() {
    try {
      LauncherApps launcher = getSystemService(LauncherApps.class);
      for (UserHandle u : getSystemService(UserManager.class).getUserProfiles())
        if (!u.equals(android.os.Process.myUserHandle())) {
          List<LauncherActivityInfo> targets = launcher.getActivityList(getPackageName(), u);
          if (!targets.isEmpty()) {
            launcher.startMainActivity(targets.get(0).getComponentName(), u, null, null);
            return;
          }
        }
      throw new IllegalStateException(getString(R.string.unavailable));
    } catch (Exception e) {
      error(e);
    }
  }

  private void setup() {
    DevicePolicyManager d = getSystemService(DevicePolicyManager.class);
    if (!d.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)) {
      message(getString(R.string.unavailable));
      return;
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.setup)
        .setMessage(R.string.setup_info)
        .setPositiveButton(
            R.string.continue_action,
            (dialog, w) -> {
              try {
                Intent i = new Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
                i.putExtra(
                    DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                    ProfileAdmin.component(this));
                provision.launch(i);
              } catch (Exception e) {
                error(e);
              }
            })
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private void pickApks() {
    if (!work && !hasTarget()) {
      setup();
      return;
    }
    if (work && !getPackageManager().canRequestPackageInstalls()) {
      message(getString(R.string.install_permission));
      safeStart(
          new Intent(
              Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
              Uri.parse("package:" + getPackageName())));
      return;
    }
    Intent i =
        new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    picker.launch(i);
  }

  private void cloneApp(ApplicationInfo a) {
    if (!hasTarget()) {
      setup();
      return;
    }
    background(
        () -> {
          File archive = FilesIo.archive(this, a.packageName);
          Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", archive);
          Intent i =
              new Intent("id.viapps.clone.IMPORT")
                  .setDataAndType(uri, "application/zip")
                  .addCategory(Intent.CATEGORY_DEFAULT)
                  .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
          i.setClipData(ClipData.newRawUri("APK set", uri));
          routeToWork(i);
          runOnUiThread(() -> safeStart(i));
          return getString(R.string.clone_instructions);
        });
  }

  private void routeToWork(Intent intent) throws IOException {
    intent.addCategory(Intent.CATEGORY_DEFAULT);
    List<ResolveInfo> matches = getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
    for (ResolveInfo r : matches) {
      if ("android".equals(r.activityInfo.packageName)) {
        intent.setComponent(new ComponentName(r.activityInfo.packageName, r.activityInfo.name));
        return;
      }
    }
    throw new IOException("Work profile is unavailable or cross-profile forwarding is blocked");
  }

  private void actions(ApplicationInfo a) {
    List<String> names = new ArrayList<>();
    List<Runnable> tasks = new ArrayList<>();
    java.util.function.BiConsumer<Integer, Runnable> add =
        (id, r) -> {
          names.add(getString(id));
          tasks.add(r);
        };
    add.accept(R.string.open, () -> launch(a));
    if (!work) add.accept(R.string.clone, () -> cloneApp(a));
    add.accept(R.string.configure, () -> configure(a));
    add.accept(
        R.string.custom_icon,
        () -> {
          iconPackage = a.packageName;
          iconPicker.launch(new String[] {"image/*"});
        });
    add.accept(R.string.shortcut, () -> pin(a));
    add.accept(
        R.string.details,
        () ->
            safeStart(
                new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + a.packageName))));
    add.accept(
        R.string.notifications,
        () ->
            safeStart(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)));
    add.accept(R.string.usage, () -> usage(a));
    add.accept(
        R.string.export_apks,
        () -> {
          exportPackage = a.packageName;
          exportApks.launch(a.packageName + ".apks");
        });
    if (work) {
      add.accept(R.string.freeze, () -> toggleFreeze(a));
      add.accept(R.string.clear_data, () -> clearData(a));
      add.accept(
          R.string.delete,
          () -> safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.packageName))));
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle(label(a))
        .setItems(names.toArray(new String[0]), (d, w) -> tasks.get(w).run())
        .show();
  }

  private void launch(ApplicationInfo a) {
    try {
      if (work) {
        String[] failed =
            getSystemService(DevicePolicyManager.class)
                .setPackagesSuspended(
                    ProfileAdmin.component(this), new String[] {a.packageName}, false);
        if (failed.length > 0)
          throw new IllegalStateException("Android could not unfreeze this app");
      }
      Intent i = getPackageManager().getLaunchIntentForPackage(a.packageName);
      if (i == null) throw new IllegalStateException(getString(R.string.no_launch));
      startActivity(i);
    } catch (Exception e) {
      error(e);
    }
  }

  private void toggleFreeze(ApplicationInfo a) {
    try {
      boolean suspended = getSystemService(DevicePolicyManager.class).isPackageSuspended(ProfileAdmin.component(this), a.packageName);
      String[] failed =
          getSystemService(DevicePolicyManager.class)
              .setPackagesSuspended(
                  ProfileAdmin.component(this), new String[] {a.packageName}, !suspended);
      if (failed.length > 0) throw new IllegalStateException("Android rejected app suspension");
      reload();
    } catch (Exception e) {
      error(e);
    }
  }

  private void clearData(ApplicationInfo a) {
    if (Build.VERSION.SDK_INT < 28) {
      safeStart(
          new Intent(
              Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.packageName)));
      return;
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.clear_data)
        .setMessage(R.string.clear_confirm)
        .setPositiveButton(
            R.string.continue_action,
            (d, w) -> {
              try {
                getSystemService(DevicePolicyManager.class)
                    .clearApplicationUserData(
                        ProfileAdmin.component(this),
                        a.packageName,
                        getMainExecutor(),
                        (pkg, ok) ->
                            message(ok ? getString(R.string.done) : getString(R.string.error)));
              } catch (Exception e) {
                error(e);
              }
            })
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private void configure(ApplicationInfo a) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(24), dp(8), dp(24), dp(8));
    EditText name = new EditText(this), group = new EditText(this);
    name.setHint(R.string.name);
    name.setText(label(a));
    name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(100)});
    group.setHint(R.string.group);
    group.setText(group(a.packageName));
    group.setFilters(new InputFilter[] {new InputFilter.LengthFilter(60)});
    Spinner color = new Spinner(this);
    color.setAdapter(
        new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {
              getString(R.string.blue), getString(R.string.green), getString(R.string.violet)
            }));
    CloneConfig.Entry old = config.instances.get(a.packageName);
    if (old != null)
      color.setSelection(Arrays.asList("blue", "green", "violet").indexOf(old.color));
    box.addView(name);
    box.addView(group);
    box.addView(color);
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.configure)
        .setView(box)
        .setPositiveButton(
            R.string.save,
            (d, w) -> {
              CloneConfig.Entry e = new CloneConfig.Entry();
              e.name = name.getText().toString().trim();
              e.group = group.getText().toString().trim();
              e.color = new String[] {"blue", "green", "violet"}[color.getSelectedItemPosition()];
              config.instances.put(a.packageName, e);
              save();
              filter();
            })
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private Bitmap customIcon(String pkg) {
    File file = new File(new File(getFilesDir(), "icons"), pkg + ".png");
    return file.isFile() ? BitmapFactory.decodeFile(file.getPath()) : null;
  }

  private void pin(ApplicationInfo a) {
    try {
      ShortcutManager m = getSystemService(ShortcutManager.class);
      if (!m.isRequestPinShortcutSupported()) {
        message(getString(R.string.shortcut_info));
        return;
      }
      Intent launch = getPackageManager().getLaunchIntentForPackage(a.packageName);
      if (launch == null) throw new IllegalStateException(getString(R.string.no_launch));
      Bitmap bitmap = customIcon(a.packageName);
      if (bitmap == null) {
        Drawable d = a.loadIcon(getPackageManager());
        bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, 192, 192);
        d.draw(new Canvas(bitmap));
      }
      ShortcutInfo shortcut =
          new ShortcutInfo.Builder(this, "clone-" + a.packageName)
              .setShortLabel(label(a))
              .setIcon(Icon.createWithBitmap(bitmap))
              .setIntent(launch)
              .build();
      m.requestPinShortcut(shortcut, null);
    } catch (Exception e) {
      error(e);
    }
  }

  private void usage(ApplicationInfo a) {
    background(
        () -> {
          try {
            StorageStats stats =
                getSystemService(StorageStatsManager.class)
                    .queryStatsForPackage(
                        StorageManager.UUID_DEFAULT,
                        a.packageName,
                        android.os.Process.myUserHandle());
            return label(a)
                + "\nAPK: "
                + android.text.format.Formatter.formatFileSize(this, stats.getAppBytes())
                + "\nData: "
                + android.text.format.Formatter.formatFileSize(this, stats.getDataBytes())
                + "\nCache: "
                + android.text.format.Formatter.formatFileSize(this, stats.getCacheBytes());
          } catch (SecurityException e) {
            runOnUiThread(() -> safeStart(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
            return getString(R.string.usage_permission);
          }
        });
  }

  private void sortDialog() {
    String[] keys = {"name", "group", "recent"};
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.sort)
        .setSingleChoiceItems(
            new String[] {
              getString(R.string.sort_name),
              getString(R.string.sort_group),
              getString(R.string.sort_recent)
            },
            Arrays.asList(keys).indexOf(config.sort),
            (d, w) -> {
              config.sort = keys[w];
              save();
              filter();
              d.dismiss();
            })
        .show();
  }

  private void settings() {
    String[] names = {
      getString(R.string.theme),
      getString(R.string.language),
      getString(R.string.export_config),
      getString(R.string.import_config),
      getString(R.string.backup),
      getString(R.string.diagnostics)
    };
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.settings)
        .setItems(
            names,
            (d, w) -> {
              switch (w) {
                case 0:
                  chooseTheme();
                  break;
                case 1:
                  chooseLanguage();
                  break;
                case 2:
                  exportConfig.launch("ViApps-configuration.json");
                  break;
                case 3:
                  importConfig.launch(
                      new String[] {"application/json", "text/plain", "application/octet-stream"});
                  break;
                case 4:
                  message(getString(R.string.backup_info));
                  break;
                default:
                  diagnostics();
              }
            })
        .setNeutralButton(R.string.app_name, (d, w) -> message(getString(R.string.free_info)))
        .show();
  }

  private void chooseTheme() {
    String[] keys = {"system", "light", "dark"};
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.theme)
        .setSingleChoiceItems(
            new String[] {
              getString(R.string.system), getString(R.string.light), getString(R.string.dark)
            },
            Arrays.asList(keys).indexOf(config.theme),
            (d, w) -> {
              config.theme = keys[w];
              save();
              d.dismiss();
              applyPreferences();
            })
        .show();
  }

  private void chooseLanguage() {
    String[] keys = {"system", "en", "in"};
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.language)
        .setSingleChoiceItems(
            new String[] {getString(R.string.system), "English", "Bahasa Indonesia"},
            Arrays.asList(keys).indexOf(config.language),
            (d, w) -> {
              config.language = keys[w];
              save();
              d.dismiss();
              applyPreferences();
            })
        .show();
  }

  private void diagnostics() {
    ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
    getSystemService(ActivityManager.class).getMemoryInfo(m);
    Debug.MemoryInfo own = new Debug.MemoryInfo();
    Debug.getMemoryInfo(own);
    message(
        "ViApps 0.1.0-alpha01\nAndroid "
            + Build.VERSION.RELEASE
            + " / API "
            + Build.VERSION.SDK_INT
            + "\n"
            + Build.MANUFACTURER
            + " "
            + Build.MODEL
            + "\nABI: "
            + String.join(", ", Build.SUPPORTED_ABIS)
            + "\nWork profile: "
            + work
            + "\nRAM available / total: "
            + android.text.format.Formatter.formatFileSize(this, m.availMem)
            + " / "
            + android.text.format.Formatter.formatFileSize(this, m.totalMem)
            + "\nViApps PSS: "
            + own.getTotalPss()
            + " KiB\nFree storage: "
            + android.text.format.Formatter.formatFileSize(this, getFilesDir().getUsableSpace())
            + "\nLast install: "
            + getSharedPreferences("install", 0).getString("status", "none")
            + "\n\n"
            + getString(R.string.limitations));
  }

  private void save() {
    try {
      store.save(config);
    } catch (Exception e) {
      error(e);
    }
  }

  private void safeStart(Intent i) {
    try {
      startActivity(i);
    } catch (Exception e) {
      error(e);
    }
  }

  private void message(String text) {
    if (!isFinishing() && !isDestroyed())
      new MaterialAlertDialogBuilder(this)
          .setMessage(text)
          .setPositiveButton(R.string.ok, null)
          .show();
  }

  private void error(Exception e) {
    message(
        getString(R.string.error)
            + "\n"
            + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
  }

  private void background(Callable<String> task) {
    io.execute(
        () -> {
          try {
            String result = task.call();
            runOnUiThread(() -> message(result));
          } catch (Exception e) {
            runOnUiThread(() -> error(e));
          }
        });
  }

  private class AppsAdapter extends RecyclerView.Adapter<AppHolder> {
    public AppHolder onCreateViewHolder(ViewGroup parent, int type) {
      MaterialCardView card = new MaterialCardView(MainActivity.this);
      RecyclerView.LayoutParams rp = new RecyclerView.LayoutParams(-1, -2);
      rp.setMargins(dp(6), dp(6), dp(6), dp(6));
      card.setLayoutParams(rp);
      card.setRadius(dp(20));
      card.setStrokeWidth(dp(1));
      LinearLayout row = new LinearLayout(MainActivity.this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(dp(16), dp(18), dp(16), dp(18));
      ImageView icon = new ImageView(MainActivity.this);
      row.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));
      LinearLayout texts = new LinearLayout(MainActivity.this);
      texts.setOrientation(LinearLayout.VERTICAL);
      texts.setPadding(dp(16), 0, 0, 0);
      TextView title = new TextView(MainActivity.this);
      title.setTextSize(17);
      title.setMaxLines(2);
      TextView sub = new TextView(MainActivity.this);
      sub.setTextSize(12);
      sub.setMaxLines(2);
      texts.addView(title);
      texts.addView(sub);
      row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
      card.addView(row);
      return new AppHolder(card, icon, title, sub);
    }

    public void onBindViewHolder(AppHolder h, int pos) {
      ApplicationInfo a = shown.get(pos);
      h.title.setText(label(a));
      boolean frozen = (a.flags & ApplicationInfo.FLAG_SUSPENDED) != 0;
      h.sub.setText(
          (frozen ? "❄ " : "")
              + group(a.packageName)
              + (group(a.packageName).isEmpty() ? "" : " · ")
              + a.packageName);
      Bitmap icon = customIcon(a.packageName);
      if (icon != null) h.icon.setImageBitmap(icon);
      else h.icon.setImageDrawable(a.loadIcon(getPackageManager()));
      CloneConfig.Entry e = config.instances.get(a.packageName);
      int color =
          e != null && "green".equals(e.color)
              ? 0xff087f61
              : e != null && "violet".equals(e.color) ? 0xff8055c7 : 0xff2062d6;
      ((MaterialCardView) h.itemView).setStrokeColor(color);
      h.itemView.setOnClickListener(v -> actions(a));
      h.itemView.setContentDescription(label(a));
    }

    public int getItemCount() {
      return shown.size();
    }
  }

  private static class AppHolder extends RecyclerView.ViewHolder {
    final ImageView icon;
    final TextView title, sub;

    AppHolder(View v, ImageView i, TextView t, TextView s) {
      super(v);
      icon = i;
      title = t;
      sub = s;
    }
  }
}
