# Verification and reproduction

## Host tests

`./gradlew :core:test :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest :fixture:assembleDebug`

The core suite covers safe archive extraction, expansion limits, traversal rejection, OBB rejection, APKS variant selection, split-set identity checks, binary XML truncations/mutations, and configuration round trips/schema/size/nesting validation. JUnit XML in `docs/evidence` is raw evidence, not a hand-written pass list.

## Android instrumentation

`./gradlew :app:connectedDebugAndroidTest`

Tests launch/recreate the UI, persist configuration, parse a real installed APK, export its bytes unchanged, reject installation outside a managed profile, and verify that ViApps declares neither INTERNET nor BILLING permission. These tests do not log into external services.

## Work-profile integration scenario

Use a disposable emulator or explicitly authorized test device. Local execution used AOSP API 26 x86_64 with software CPU emulation, which is unsuitable for physical performance/battery comparisons.

1. Install the signed release APK and the debug `fixture` APK.
2. In the fixture, save `PERSONAL-ACCOUNT-ALPHA` in the personal profile.
3. Create the work profile through ViApps and Android's system provisioning UI. Inspect `adb shell dumpsys device_policy` to confirm ViApps is profile owner only for the work user.
4. Select the fixture in the personal ViApps list and clone it. Use a base APK plus same-signed `config.en` split to exercise split transfer.
5. Inspect `pm path --user <work-user> id.viapps.fixture` and launch the work-profile fixture. Its note must initially be empty.
6. Save a different work marker. Reopen the personal fixture and verify the original marker remains. Reopen the work fixture and verify the work marker remains.
7. Clone again/update compatible same-signed APKs. Verify the work marker survives.
8. Exercise freeze/resume, rename/group, configuration export/import, portrait/landscape and tablet-size layouts. Record successes and failures individually.

Do not describe fixture notes as real authenticated social-media accounts. Do not report a step as PASS until its output has been captured. See COMPATIBILITY.md for the actual completed scope.

## Release checks

`apksigner verify --verbose --print-certs <signed.apk>` and `sha256sum <signed.apk>`.

Verify signed APK installation, not only a debug build. The release gate deliberately rejects `v1.0.0` until full acceptance criteria are met. The persistent signing key is stored privately and is never included in source, release assets or Actions logs.

## Reproduce the split fixture

Build `:fixture:assembleDebug`, then run `python3 scripts/build_split_fixture.py --sdk "$ANDROID_HOME" --debug-keystore /path/to/debug.keystore`. The debug key must be the same one used for the fixture base. Install the base and generated config.en.apk using `adb install-multiple`, then clone **ViApps Test Notes** using the personal-profile ViApps UI. This exercises the actual base + split export/import path, rather than installing the work copy with adb.

The fixture stores the **Account / private note** field only after tapping **SAVE**. Set different markers in the personal and work copies, reopen each, then repeat cloning and verify the work marker survives the compatible reinstall. These synthetic markers demonstrate local data separation, not successful sign-in to any external service.

## Android 8 accessibility harness limitation

On the local AOSP API 26 image, UIAutomator's accessibility connection triggered `SecurityException: getPackageUid ... INTERACT_ACROSS_USERS` in `AccessibilityManager.addAccessibilityInteractionConnection` for work-profile activities, including a work activity left in the background. The stack is recorded in `evidence/accessibility-api26.txt`. The app must not request privileged cross-user permissions or conceal this failure. For the remaining local integration checks, the harness used screenshots, normal input events and package/activity state, without the accessibility dump tool. Accessibility-service compatibility on this Android version remains unresolved and is not reported as PASS.
