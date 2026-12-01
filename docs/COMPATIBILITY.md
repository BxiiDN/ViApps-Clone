# ViApps Clone compatibility report

Date: 2026-12-01. Version: 0.1.0-alpha01. Full requested v1.0.0 scope is NOT complete.

PASS means the named evidence passed within its stated scope. PARTIAL means incomplete implementation or evidence. NOT TESTED is not PASS. FAIL includes unmet acceptance criteria, even when the OS limitation is understood.

| Feature | Implementation | Testing | Android tested | Device tested | Evidence | Constraints / solution |
|---|---|---|---|---|---|---|
| Unit tests and malformed-input handling | PASS | PASS | N/A | Host JVM 21 | 32 JUnit tests, 0 failures. TEST-*.xml in docs/evidence. Includes 7,000 malformed/mutated manifest cases. | Does not establish third-party app compatibility. |
| APK installation and signature | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | final-release-install-api26.txt, release-signature.txt | Signed alpha installed and opened. Physical hardware remains untested. |
| Instrumentation and UI recreation | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | instrumentation-api26.txt: OK (6 tests) | Six targeted tests, not full UX coverage. |
| Create work profile without root | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | provision-success-api26.txt; profile-restrictions-after-api26.txt | System provisioning consent is required. Existing work profiles can prevent creation. |
| Clone installed applications | PARTIAL | PASS | 8 / API 26 | AOSP x86_64 emulator | clone-installed-api26.txt; work-note-initial-api26.png | Fixture base + config.en cloned through ViApps UI and system installer. One additional copy only. |
| Multiple independent clones of the same app | PARTIAL | FAIL | All | All | Architecture review | One additional work-profile installation only. Arbitrary many instances are NOT implemented. |
| Open original and clone independently | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | profile-processes-api26.txt; separate note screenshots | Both fixture processes observed concurrently under u0_a67 and u10_a67. External accounts untested. |
| Private data/cache/login isolation | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | personal-note-api26.xml; personal-note-isolated-api26.png; work-note-saved-api26.png | Distinct persisted fixture markers. Cache and actual third-party login tokens not separately tested. |
| Standalone APK import | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | storage-import-confirm-api26.png; storage-import-installed-api26.txt | Selected fixture APK in personal Downloads through SAF, forwarded to work, confirmed native installer. This test used final signed alpha. |
| Split APK and device-specific APKS | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | fixture-split-installed-api26.txt; clone-installed-api26.txt; matching-set JVM tests | Only matching base + splits, no arbitrary mixing of variants. |
| Bundletool APKS variants | PARTIAL | PASS | N/A | Host JVM 21 | ApkArchiveTest universal selection and ambiguous-set rejection | Only universal.apk or already selected device-specific sets. Multi-variant toc.pb archives are rejected. |
| XAPK import | PARTIAL | PARTIAL | N/A | Host JVM 21 | ZIP extraction and OBB rejection unit tests | APK-only containers supported. OBB/data expansion installation is not implemented. |
| 32-bit / 64-bit / ARM / x86_64 | PARTIAL | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Java-only host APK installed on x86_64 | ARM32/ARM64 app execution and Xiaomi Pad 6 not tested. Device must natively support guest ABI. |
| Social / productivity / games | PARTIAL | NOT TESTED | None | No third-party devices/apps | No external account credentials were used | No universal app/game compatibility claim. |
| Custom name | PASS | NOT TESTED | None | None | Local metadata editing implemented | Name applies to ViApps list and shortcut, not signed app manifest. |
| Custom icon | PARTIAL | NOT TESTED | None | None | Image document picker and bounded decode implemented | Icon applies to ViApps and requested shortcuts. Config export excludes icon files. |
| Internal instance identity | PARTIAL | NOT TESTED | 8 / API 26 | AOSP x86_64 emulator | profile-processes-api26.txt: u0_a67 and u10_a67 | Package identity remains original. Arbitrary identity editing is not available. |
| Home-screen shortcut | PASS | NOT TESTED | None | None | ShortcutManager.requestPinShortcut | Requires launcher support. Frozen apps must be resumed in ViApps first. |
| Independent permissions | PASS | NOT TESTED | None | None | Profile-scoped Android app details | Permissions are set through Android Settings, not fabricated in-app switches. |
| Independent notifications | PASS | NOT TESTED | None | None | Profile-scoped notification settings intent | Actual notification delivery not tested. |
| Rename/group/accent metadata | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Config persistence instrumentation and validation tests | Dialog interaction and group sorting not yet verified. |
| Open apps | PASS | NOT TESTED | None | None | PackageManager launch intent | Apps with no launcher activity report an error. |
| Freeze/resume and force stop | PARTIAL | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | frozen-api26.txt and frozen-api26.png | Work-only suspension and resume through Open verified in frozen-api26.txt/resumed-api26.txt. Settings force-stop untested. Suspension is not force stop. |
| Update and keep data | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | work-note-after-reinstall-api26.png; fixture-after-reinstall-api26.txt | Compatible same-version reinstall kept WORK-ACCOUNT-BETA. Version upgrade/downgrade and signature mismatch runtime tests remain pending. |
| Uninstall clone | PASS | NOT TESTED | None | None | System uninstall confirmation | Only requested in ViApps-owned work profile. |
| Backup/restore private app data | PARTIAL | FAIL | All | All | No private-data extraction API exists for this app | Use the cloned app’s own authorized export/import. ViApps does not implement generic private-data backup. |
| Export/import configuration | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | Config persistence + roundtrip/schema/size tests | Tests cover file persistence and JSON codec. SAF UI export/import still requires testing. |
| Export installed APK set | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | installedApkExportPreservesBytes instrumentation | APK code only, not app data. |
| Clear cache separately from data | PARTIAL | NOT TESTED | None | None | Android Settings storage page | Cache clearing delegates to Android Settings. Clear data API is guarded for API 28+ with Settings fallback on 26/27. |
| RAM and storage usage | PARTIAL | NOT TESTED | None | None | StorageStatsManager, ActivityManager.MemoryInfo and Debug.MemoryInfo | Needs usage-access consent for other-app storage. Reports system RAM/ViApps PSS, not per-clone process RAM. |
| Search and sort | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Name filtering used to locate fixture during clone testing | Filtering verified. Sort ordering not independently tested. |
| Detect newly installed apps | PASS | NOT TESTED | None | None | Reload on activity resume | No continuously running background watcher. |
| Android 8 to 17 | PARTIAL | PARTIAL | 8 / API 26 only | AOSP x86_64 emulator | minSdk 26, compileSdk 37.0, targetSdk 37 | SDK range is not a compatibility proof. CI matrix 26/30/35/37.0 configured, results pending. |
| HyperOS / MIUI / One UI / ColorOS / OxygenOS / Stock | PARTIAL | PARTIAL | AOSP Android 8 | AOSP x86_64 emulator | Only AOSP emulator used locally | All named OEM ROMs, especially Xiaomi Pad 6 Android 17, NOT TESTED. |
| Google Play Services | PARTIAL | NOT TESTED | None | None | Use only OEM/licensed work-profile provisioning | No GMS binaries, certification claims or integrity workarounds. |
| Camera / microphone / location / storage / network | PARTIAL | NOT TESTED | None | None | Installed app’s ordinary Android permissions | Actual hardware and network behavior need separate tests. ViApps itself has no INTERNET permission. |
| Portrait / landscape / resize / tablet | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Adaptive column logic; recreation instrumentation passes | rotation-api26.png verifies landscape after portrait. tablet-landscape-api26.png uses a simulated 1920x1200 logical display (letterboxed by the emulator). Physical tablets, multiwindow and large fonts untested. |
| Material 3 and light/dark modes | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Material 1.12.0, AppCompat themes; launch UI verified | Light/system and selected dark theme visually verified: phone-api26.png and dark-api26.png. Not an exhaustive accessibility/contrast audit. |
| English and Indonesian | PASS | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | Paired localized resources; English UI launch | Selected Bahasa Indonesia and verified indonesian-api26.png and rotation-api26.png. Low-level exception/diagnostic details may remain English. |
| Original logo | PASS | PASS | N/A | Source asset | art/viapps-logo.png, generated for ViApps | No copied InfiniteClone branding. |
| No login/ads/subscription/IAP/server | PASS | PASS | 8 / API 26 | AOSP x86_64 emulator | No account/billing/analytics implementation; instrumentation checks no INTERNET/BILLING permission | All implemented features are free. |
| Repeated cloning | PARTIAL | PASS | 8 / API 26 | AOSP x86_64 emulator | integration-api26.md; work-note-after-reinstall-api26.png | Second clone operation updated the existing work copy and preserved data. Not an endurance test or unlimited copies. |
| Multiple live third-party accounts | PARTIAL | NOT TESTED | None | None | OS isolation is the foundation, not evidence of login success | No credentials or live service accounts tested. |
| Crash / ANR / leak / performance / battery | PARTIAL | PARTIAL | 8 / API 26 | AOSP x86_64 emulator | accessibility-api26.txt; other runtime test evidence | UIAutomator triggers framework cross-user SecurityException for work activities. Accessibility compatibility unresolved. No endurance/leak/battery benchmark. |
| GitHub Actions | PASS | NOT TESTED | 26/30/35/37.0 configured | GitHub-hosted runners | ci.yml and import-and-release.yml committed through signed-in browser | Remote build and emulator execution not yet verified. |
| Stable v1.0.0 release | PARTIAL | FAIL | All | All | docs/release-gate.json stable_ready=false | Do not tag v1.0.0. Alpha may be published with explicit limitations. |
