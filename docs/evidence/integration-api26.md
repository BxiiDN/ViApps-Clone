# Local signed-alpha integration record

Date: 2026-12-01. Device: disposable AOSP Android 8/API 26 x86_64 emulator. ViApps release version: 0.1.0-alpha01, certificate recorded in release-signature.txt. No physical-device or third-party-account conclusions are drawn.

1. Installed the signed release APK and launched ViApps in user 0.
2. Created work profile user 10 through Android's provisioning consent. DevicePolicyManager reports ViApps as profile owner.
3. Fixed the activity-result provisioning contract, cross-profile intent filter direction, and the owned profile's default unknown-source restriction after reproducing failures. Standard per-source installation consent and PackageInstaller confirmation remain in place.
4. Installed the test fixture's base and matching config.en split in the PERSONAL profile using adb. Set and saved PERSONAL-ACCOUNT-ALPHA in its UI.
5. Selected ViApps Test Notes > Clone into work profile in ViApps, confirmed the two APKs, granted installation-source consent through Android Settings, and confirmed Android's installer. No adb installation was used for the work copy.
6. `pm path --user 10 id.viapps.fixture` reports base.apk and split_config.en.apk. The work copy initially showed an empty private note.
7. Saved WORK-ACCOUNT-BETA in the work copy, then reopened the original. Its UI and debug-fixture private preferences still contain PERSONAL-ACCOUNT-ALPHA. Both processes are observed concurrently under distinct Android user UIDs.

8. Repeated the same ViApps clone operation. Android showed its update confirmation. After reinstalling and force-stopping/reopening the work fixture, WORK-ACCOUNT-BETA remained. This verifies compatible same-version reinstall, not a version-code upgrade or long-run endurance.

Evidence: work-note-after-reinstall-api26.png, fixture-after-reinstall-api26.txt, clone-installed-api26.txt, profile-processes-api26.txt, personal-note-api26.xml, work-note-initial-api26.png, work-note-saved-api26.png, personal-note-isolated-api26.png, provision-success-api26.txt, profile-restrictions-before-api26.txt and profile-restrictions-after-api26.txt.

UIAutomator accessibility inspection triggered a framework cross-user SecurityException in work activities, including background work activities. Subsequent integration steps used screenshots and ordinary input events. This unresolved Android 8 accessibility limitation is recorded in accessibility-api26.txt, not hidden or counted as a pass.

9. The final signed APK installed successfully after restarting the emulator. Selected a standalone fixture APK from personal Downloads through SAF. ViApps forwarded its granted content URI into the work profile and completed the native update. See storage-import-confirm-api26.png and storage-import-installed-api26.txt.
10. Work-only freeze showed suspended=true for user 10 and false for user 0. Opening from ViApps resumed the work app. The saved work marker remained visible.
11. Selected dark theme and Bahasa Indonesia. Verified portrait, landscape after rotation, and a simulated logical 1920x1200 display with density 240. The latter is letterboxed by the emulator, not a physical tablet test. See dark-api26.png, indonesian-api26.png, rotation-api26.png and tablet-landscape-api26.png.

The emulator process exited unexpectedly during a concurrent build; it was restarted with the existing test data. This host/emulator interruption is not counted as an app test pass or as a physical-device crash result. Final-runtime-api26.txt records the final smoke session.
