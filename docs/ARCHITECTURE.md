# Architecture decision, 2026-12-01

## Repository audit

`BxiiDN/ViApps-Clone` was empty on initial clone, with no commits, build files, CI, tests or prior release. GitHub connector reported admin/push access. No user code was overwritten.

## Evaluated alternatives

| Candidate | Inspected revision/source | Decision |
|---|---|---|
| Android managed profiles | Public DevicePolicyManager, LauncherApps, PackageInstaller APIs | Selected for OS-enforced data isolation and original signatures. One additional installation per package, subject to OEM provisioning support. |
| PeterCxy/Shelter | `0afac87b2dc34e58652d6bb3cebb61b1baaf1b98`, GPL-3.0 | Reviewed as architectural reference. No source copied. Its work-profile model shares the same instance limit. |
| fdavids77/BlackBoxReborn | `7b86a9d62a974650e0659825758931cd91140827` | Rejected for this release. Root LICENSE says Apache-2.0 while README says GPL-3.0. Includes private API/native hooks and UID-spoof research. Android 17 compatibility claims are not independent test evidence. |
| ZENINXOP/BlackBox | Public README reviewed 2026-12-01 | README places Android 16/17 support in paid edition. Does not satisfy a fully free source requirement. Not incorporated. |
| InfiniteClone | Public Google Play listing `com.tqz.appinf` | Product reference only. No APK/source decompilation or proprietary code used. |

## Boundaries

`core`: pure Java bounded ZIP import, binary XML identity parsing, APK set validation and portable configuration.

`app`: Material 3 activity, Android provisioning receiver, system installer, configuration persistence, SAF file access and work-profile management.

`fixture`: small local note app with separate private preferences. Used to demonstrate actual Android data separation and update retention, not external social account compatibility.

Personal app files travel through FileProvider read-only grants and Android's cross-profile intent forwarder. The receiving activity always asks for confirmation and refuses installation outside ViApps' own work profile. Exported APKs preserve bytes/signatures. Only the system installer grants installation success.

No INTERNET permission, analytics, billing, remote service, root, hidden API reflection, DRM/Play Integrity/anti-cheat bypass, or bundled GMS.

## Security and operations

- Archive entry names are never used as destination paths. Reject traversal, absolute paths, Windows paths, duplicate names, excessive entry counts, missing bases, duplicate splits and mixed identities/versions.
- Copy in 64 KiB chunks with an expanded byte budget and free-space checks. Clean staging on failure and cancellation.
- Configuration is size/schema/field validated before atomic replacement. It excludes APK permissions, private data, sessions and icon file paths.
- Android controls signatures, permissions and profile UIDs. ViApps cannot promise that every game or bank permits work-profile use.
- Freeze uses public package suspension. Force stop/cache reset use visible Android Settings controls. No fabricated success state.

## Sources

- https://developer.android.com/reference/android/app/admin/DevicePolicyManager
- https://developer.android.com/reference/android/content/pm/PackageInstaller
- https://source.android.com/docs/devices/admin/managed-profiles
- https://developer.android.com/build/releases/agp-9-1-0-release-notes
- https://github.com/PeterCxy/Shelter
- https://github.com/fdavids77/BlackBoxReborn
- https://github.com/ZENINXOP/BlackBox
- https://play.google.com/store/apps/details?id=com.tqz.appinf

Android keeps package code/version at device scope while maintaining installation state and app data per user. This architecture does not promise different versions of the same package across profiles. A compatible update may update code used by the personal installation too.
