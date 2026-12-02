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

`build-logic` depends on the Gradle plugin artifacts of AGP, Kotlin, the Compose compiler and ktlint (the same plugins the template applied directly).

## Official Android skills
Installed in `.claude/skills/`: `android-cli`, `testing-setup`. Others are added when a module needs them.
