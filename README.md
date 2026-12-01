# ViApps Clone

Free, open-source Android app isolation using Android work profiles. No ViApps account, ads, billing SDK, subscriptions, telemetry, or server. All implemented features are free. Apache-2.0.

## Current status: 0.1.0-alpha01, not v1.0.0

This is an alpha implementation, **not an unlimited virtualization engine**. Android work profiles provide one additional installation of a package, with a separate OS user/UID and private app data. The Android/OEM profile limit is not a paid feature limit. Do not replace an existing work profile managed by another app or employer.

The requested full v1.0.0 acceptance criteria are not met. See [feature evidence](docs/COMPATIBILITY.md), [architecture decision](docs/ARCHITECTURE.md) and [release gate](docs/release-gate.json). Android 17/Xiaomi Pad 6 support must not be inferred from targetSdk or a successful build.

## Implemented workflows

- Create an Android-managed work profile through the system consent UI.
- Copy an installed personal app, including its splits, through a URI-granted cross-profile transfer. Original APK signatures are preserved.
- Import standalone APKs, selected base + split APK files, flat/device-specific APKS, universal bundletool APKS, and APK-only XAPK archives.
- Validate package name, version, unique splits and presence of one base before handing signature/ABI/update checks to Android PackageInstaller.
- Open, suspend/resume and request uninstall of cloned apps. Android Settings handles force stop, permissions, notifications and cache clearing.
- Set ViApps display names, groups, accent colors and custom shortcut icons. Pin shortcuts through the launcher.
- Export/import validated JSON preferences. Export installed APK sets. Data backup uses the cloned app's own supported export/import feature.
- Search/sort; refresh installed apps on resume; storage usage through Android's usage-access permission; system RAM and ViApps PSS diagnostics.
- Material 3 light/dark/system theme, English/Indonesian, 1/2/3-column layouts according to window width.

## Explicit limitations

- One work-profile copy per app, not arbitrary independent instances. Android shares installed package code across users, so package updates can affect both profiles even though private data stays separate. Independent app versions are not provided.
- No private third-party app-data extraction, no account token copying, no shared UID virtualization, no APK rewriting, no security/integrity bypass.
- Name/icon changes affect the ViApps list and requested launcher shortcut, not the signed app's manifest or its notifications.
- Targeted bundletool archives with multiple variants are rejected unless they contain `universal.apk`. Export device-specific splits instead. XAPK archives containing OBB expansion files are rejected and must use the game's official installer.
- Work-profile GMS must come from the device's licensed, official provisioning/Play installation. ViApps does not bundle Google binaries or supply Google certification.
- ABI support follows the device OS. No ARM emulation or 32-bit compatibility layer is included.
- Android cannot expose arbitrary third-party process RAM to this unprivileged app. Diagnostics reports system RAM and ViApps memory, not fabricated clone RAM.

## Build

JDK 17 or 21, Gradle 9.3.1, AGP 9.1.1, SDK platform `platforms;android-37.0`, build tools 36.0.0.

```sh
./gradlew :core:test :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest :fixture:assembleDebug
./gradlew :app:connectedDebugAndroidTest
```

Use an isolated emulator for `fixture`, which is a local note app for checking data separation. Never install test fixtures or change profiles on your daily device through scripts without reviewing commands.

Release signing requires `VIAPPS_KEYSTORE`, `VIAPPS_STORE_PASSWORD`, `VIAPPS_KEY_PASSWORD`; alias `viapps`. Private keys must never be committed. See [release instructions](docs/RELEASING.md).

## Use

1. Install ViApps in the personal profile and choose **Create clone space**. Complete Android's system consent screens.
2. Choose an installed personal app, then **Clone into work profile**. Review and approve the install in the work profile. On the first installation, Android may ask you to allow ViApps as an APK installation source within that profile. Alternatively use **Add clone** in either profile to choose local files. Files selected in the personal profile are forwarded to the work profile with temporary read grants.
3. Open work-profile ViApps to manage isolated clones. The Android launcher marks work apps with a briefcase badge.
4. For an update, import a newer APK with the same package and compatible signing identity. Android retains that profile's existing data. Signature mismatches are rejected.

Do not delete the work profile to troubleshoot updates. Android deletes all of that profile's local app data when a profile is removed.

## Source and licensing

Original implementation against public Android APIs. Shelter and BlackBox were evaluated, but no engine code was incorporated. See [dependency and upstream review](docs/DEPENDENCIES.md). The original logo was generated for this project. Source for the bundled app, tests and assets is in this repository.
