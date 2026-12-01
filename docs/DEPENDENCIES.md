# Dependency/license review

No InfiniteClone source or binary is included. No virtualization engine is vendored. The application source is Apache-2.0.

| Direct dependency | Pinned version | Upstream license |
|---|---|---|
| AndroidX AppCompat | 1.7.0 | Apache-2.0 |
| AndroidX Activity | 1.9.3 | Apache-2.0 |
| AndroidX RecyclerView | 1.3.2 | Apache-2.0 |
| Material Components for Android | 1.12.0 | Apache-2.0 |
| Gson | 2.11.0 | Apache-2.0 |
| JUnit | 4.13.2, tests only | EPL-1.0 |
| AndroidX Test runner/rules/ext/Espresso | pinned in app/build.gradle, tests only | Apache-2.0 |
| Android Gradle Plugin | 9.1.1, build only | Apache-2.0 |
| Gradle wrapper | 9.3.1, build only | Apache-2.0 |

Android SDK/platform tooling is downloaded under its own SDK license and is not redistributed in this repository. No Google Play Services binaries are bundled.

Runtime dependency resolution and POM license inventory are captured under `docs/evidence` when available. Transitive metadata should be rechecked for every dependency upgrade. Upstream attribution remains with each dependency. Original license texts are available from their published Maven POM/source distributions.

Sources: https://github.com/material-components/material-components-android/blob/master/LICENSE , https://github.com/google/gson/blob/main/LICENSE , https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt , https://junit.org/junit4/license.html

The resolved runtime inventory is in [runtime-license-inventory.md](evidence/runtime-license-inventory.md). Every resolved component has Apache-2.0 metadata or the Guava parent/source Apache-2.0 license. Superseded version requests are excluded.
