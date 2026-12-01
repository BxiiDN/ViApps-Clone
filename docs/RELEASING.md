# Release procedure

`v1.0.0` is blocked while `docs/release-gate.json` has `stable_ready: false`. Do not change this based on a build alone.

Stable requires evidence for the requested core scope, including repeat cloning, isolation, compatible updates, split install, backup/restore, UI, crash/ANR and performance, plus physical Xiaomi Pad 6 Android 17 validation. Arbitrary multiple instances remain unimplemented, so this architecture does not satisfy the full original stable release criteria.

Alpha releases must say exactly what was tested and what remains partial. Never use the requested `ViApps-Clone-v1.0.0.apk` filename for an alpha.

Build with a private persistent signing key, then verify:

```sh
./gradlew :core:test :app:lintDebug :app:assembleRelease
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
```

Verify installation on an emulator/device and compatible upgrade before release. Keep the same signing key for updates. Store the key/password in owner-controlled private storage or GitHub Actions secrets. Never publish them in repository files, logs or workflow artifacts. A signed build does not establish app compatibility.
