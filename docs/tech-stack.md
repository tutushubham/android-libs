# Tech stack

Versions checked 2026-11-27 against Google Maven, Maven Central and services.gradle.org (latest stable, no alpha/beta/RC). Single source of truth: `gradle/libs.versions.toml`.

| Item | Version | Why |
|---|---|---|
| Gradle | 9.9.2 | Current stable; wrapper pinned with SHA-256 |
| Android Gradle Plugin | 9.5.3 | Current stable; has built-in Kotlin support |
| Kotlin (Compose compiler plugin) | 2.4.21 | Current stable; official JetBrains plugin |
| Compose BOM | 2026.11.01 | Official AndroidX bill of materials; Material 3 + UI only |
| activity-compose | 1.13.0 | Official; `setContent` |
| lifecycle-runtime-compose / viewmodel-compose | 2.11.1 | Official; `collectAsStateWithLifecycle`, `viewModel()` |
| JUnit | 4.13.2 | Standard JVM unit test framework |
| JDK | 21 (toolchain runs build; bytecode target 17) | Installed JDK; AGP 9 compatible |
| compileSdk / targetSdk / minSdk | 37.2 / 36 / 26 | Current AndroidX artifacts require compileSdk 37.1+; target kept separate |

All dependencies are official AndroidX, JetBrains/Kotlin or JUnit. No third-party libraries.

## Notes
- Offline-unfriendly first run: the wrapper downloads Gradle from GitHub releases. If Java cannot connect (IPv6 problems), run with `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true`.
- `ANDROID_HOME` must point at the Android SDK (or create a git-ignored `local.properties` with `sdk.dir`).
- Style rules live in `.editorconfig` (`ktlint_official` defaults; `@Composable` functions exempt from camelCase naming). Auto-fix with `./gradlew ktlintFormat`.
