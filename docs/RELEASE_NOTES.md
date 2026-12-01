# ViApps Clone 0.1.0-alpha01

Initial signed alpha. This is NOT the requested complete v1.0.0 and is not an unlimited virtualization engine. All implemented features are free, without a ViApps account, ads, billing, telemetry or server.

## Available implementation

- Android work-profile provisioning and one additional installation per package.
- Installed APK/split export and cross-profile installation with original signatures.
- APK, matching base/split sets, flat APKS, universal APKS and APK-only XAPK parsing.
- Work-profile app launching, suspension, removal and Android Settings integration.
- Local names/groups/icons/shortcuts, JSON configuration export/import, search/sort.
- Material 3, light/dark modes, English/Indonesian and adaptive layouts.

## Evidence and limits

The complete feature-by-feature result is in the attached COMPATIBILITY.md and repository docs/COMPATIBILITY.csv. Raw test results and screenshots are in docs/evidence.

- 32 JVM tests passed, including archive/configuration validation and malformed manifest inputs.
- 6 instrumentation tests passed on an Android 8/API 26 x86_64 emulator.
- Final signed release APK installed and launched on that emulator. Standalone APK selection through the personal file picker, work-only freeze/resume, same-version reinstall data retention, dark mode, Indonesian and landscape UI were exercised.
- Lint and release build passed. These checks alone do not establish cloning or app compatibility.
- Android 8 work-profile provisioning and base + split APK cloning passed through the ViApps UI and Android installer. Personal/work fixture processes had different UIDs and different local note values. Live third-party accounts remain untested.
- GitHub Actions provides builds and an API 26/30/35/37.0 emulator matrix. Its remote results are separate from the local evidence above.

Not available: arbitrary multiple instances, generic private third-party data backup, OBB installation, ARM emulation, security/integrity bypasses, or guaranteed game/social/GMS support. Names/icons customize ViApps and shortcuts, not signed APK manifests.

Xiaomi Pad 6, Android 17 physical hardware, OEM ROMs, live third-party accounts, battery benchmarks and endurance/leak testing remain untested. Android 8's UIAutomator accessibility connection caused a framework cross-user exception while inspecting work-profile activities; see the recorded limitation. Do not treat this alpha as a stable daily-use release.

Verify the APK against SHA256SUMS. The signing certificate SHA-256 is `761341154622c5ea869b4802778a25d685e846833fc70eaa5d9df3afc25e400e`.
