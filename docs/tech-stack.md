# Tech stack

Versions live in `gradle/libs.versions.toml`; the toolchain line is shared with the consuming app.

| Item | Version |
|---|---|
| Gradle | 9.9.2 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.4.21 |
| Compose BOM | 2026.11.01 |
| JDK / bytecode target | 21 / 17 |
| compileSdk / targetSdk / minSdk | 37.2 / 36 / 33 |
| ktlint (plugin / tool) | 14.2.0 / 1.8.0 |
| Tests | JUnit 4.13.2; JaCoCo for coverage reports |
| Compose behaviour tests | Robolectric 4.18.1 (MIT) with `ui-test-junit4` |
| AndroidX Activity Compose (`disclosure`, `catalog`) | 1.13.0 (Apache 2.0) |
| Compose Material icons core, Material3 adaptive navigation suite (`designsystem`; icons also `catalog`) | from the Compose BOM (Apache 2.0) |
| AndroidX Window and `window-testing` (`designsystem`) | 1.5.1 (Apache 2.0) |
| AndroidX DataStore Preferences (`prefs`, `safety`) | 1.3.0 (Apache 2.0) |
| kotlinx.coroutines | 1.10.2 (Apache 2.0) |
| AndroidX Navigation 3 (`feature-api`, `catalog`) | 1.2.2 (Apache 2.0) |
| Glance app widgets with `glance-material3` and testing (`widgetkit`) | 1.2.0 (Apache 2.0) |
| AndroidX WorkManager (`widgetkit`) | 2.12.0 (Apache 2.0) |
| Photos and videos (`media`) | No new dependency: platform MediaStore, `model`, `safety`, coroutines, Robolectric in tests |
| Settings, Help, About (`settings`) | No new dependency: `prefs`, `haptics`, `feature-api`, Material 3 |
| Screenshot tests | Compose Preview Screenshot Testing 0.0.1-alpha17 (Google, experimental), AGP test suite |

`build-logic` depends on the Gradle plugin artifacts of AGP, Kotlin, the Compose compiler and ktlint (the same plugins the template applied directly).

`android preview list/render` works on this setup for `@Preview` functions in a module's main source set, but the first render downloads about 340 MB into `~/.android/cli/packs`. The build and CI do not use it; screenshot tests cover the need.

## Official Android skills
Installed in `.claude/skills/`: `adaptive`, `android-cli`, `navigation-3`, `testing-setup`, and the review checklists `android-permissions-security`, `jetpack-compose-performance`, `play-policy-insights`. Others are added when a module needs them.
