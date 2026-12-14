# Tech stack

Versions live in `gradle/libs.versions.toml`; the toolchain line is shared with the consuming app.

| Item | Version |
|---|---|
| Gradle | 9.9.2 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.4.21 |
| Compose BOM | 2026.11.01 |
| JDK / bytecode target | 21 / 17 |
| compileSdk / targetSdk / minSdk | 37.2 / 36 / 31 |
| ktlint (plugin / tool) | 14.2.0 / 1.8.0 |
| Tests | JUnit 4.13.2; JaCoCo for coverage reports |
| Compose behaviour tests | Robolectric 4.18.1 (MIT) with `ui-test-junit4` |
| Activity Result (`disclosure`) | AndroidX Activity Compose 1.13.0 (Apache 2.0) |
| Settings, Help, About (`settings`) | No new dependency: `prefs`, `haptics`, `feature-api`, Material 3 |
| Screenshot tests | Compose Preview Screenshot Testing 0.0.1-alpha17 (Google, experimental), AGP test suite |

`build-logic` depends on the Gradle plugin artifacts of AGP, Kotlin, the Compose compiler and ktlint (the same plugins the template applied directly).

`android preview list/render` works on this setup for `@Preview` functions in a module's main source set, but the first render downloads about 340 MB into `~/.android/cli/packs`. The build and CI do not use it; screenshot tests cover the need.

## Official Android skills
Installed in `.claude/skills/`: `adaptive`, `android-cli`, `navigation-3`, `testing-setup`, and the review checklists `android-permissions-security`, `jetpack-compose-performance`, `play-policy-insights`. Others are added when a module needs them.
