# android-libs

Reusable Android libraries built by the AI factory. Each module is a separate Gradle project with its own tests and README, all at one version, published as `io.github.tutushubham:<module>`. First consumer: [phone-optimizer](https://github.com/tutushubham/phone-optimizer).

Status: early. Nothing is published or released yet. Board: https://github.com/users/tutushubham/projects/2

## Highlights
- **14 modules in layers:** each with its own version, README and tests; `model` and `scan` also keep a public API dump.
- **Convention plugins** in `build-logic` (`factory.android-library`, `factory.compose`, `factory.publish` and more) keep each module's build file to a few lines, with Kotlin explicit API mode on.
- **Build guards:** `check` fails on Play-problematic permissions, layer violations, banned SDKs or booster wording.
- **Releases:** tag-based (`vX.Y.Z`, every module at one version) to GitHub Packages, with a consumer project built in CI.
- **Tests:** Compose UI tests on the JVM with Robolectric, screenshot tests, and Glance widget tests. A catalog app shows every library.

**Stack:** Kotlin 2.4, AGP 9.5, Jetpack Compose and Material 3, Navigation 3, Glance, DataStore, Coroutines, ktlint, minSdk 33. Built by the [AI Android studio](https://github.com/tutushubham/ai-factory).

## Modules
| Module | Kind | Content |
|---|---|---|
| `model` | pure Kotlin | Shared types (`model/README.md`) |
| `designsystem` | Android library (L1) | Tokens, theme, status roles, components, lists, ad slot frame, adaptive layouts (`designsystem/README.md`) |
| `prefs` | Android library (L1) | Shared settings on DataStore (`prefs/README.md`) |
| `scan` | pure Kotlin (L1) | Cancellable file scanner, delete allow-list, byte formatting (`scan/README.md`) |
| `device` | Android library (L1) | Read-only battery, memory, display; system screens (`device/README.md`) |
| `haptics` | Android library (L2) | Haptics and completion sound that respect settings (`haptics/README.md`) |
| `feature-api` | Android library (L1) | Feature entries, registry and entitlements for an app shell (`feature-api/README.md`) |
| `access` | Android library (L2) | Special access: provider contract, manager and two providers (`access/README.md`) |
| `disclosure` | Android library (L2) | Prominent disclosure sheet before a permission or special access request (`disclosure/README.md`) |
| `safety` | Android library (L2) | Preview, confirmation, protected list and history for destructive actions (`safety/README.md`) |
| `media` | Android library (L2) | Photo and video albums; trash and delete through `safety` (`media/README.md`) |
| `widgetkit` | Android library (L2) | Glance widget helpers: colour bridge, status layout, contributed buttons, refresh (`widgetkit/README.md`) |
| `settings` | Android library (L3) | Settings, Help and About screens (`settings/README.md`) |
| `testing` | Android library, test-only | Test helpers (`testing/README.md`) |
| `catalog` | sample app, not published | One row or screen per library |
| `build-logic` | included build | Convention plugins: `factory.jvm-library`, `factory.android-library`, `factory.android-app`, `factory.compose`, `factory.compose-runtime`, `factory.publish`, `factory.ui-test`, `factory.screenshot`, `factory.guards`, `factory.serialization` |

Layout, dependency rules, versioning and publishing are decided in phone-optimizer's `docs/architecture.md` (sections 2 and 3) and `docs/testing-strategy.md`.

## Releasing and using
Every module has one version, `libsVersion` in `gradle.properties`, so a module never points at a sibling that was not published with it. Releasing needs the owner's approval: set the version without `-SNAPSHOT`, merge, then push the tag `v<version>` from `main`. The release workflow checks everything with no write token, then publishes all modules to GitHub Packages. Then set the next `-SNAPSHOT` version. A published version cannot be replaced: if a publish fails part way, release the next patch version. `bash scripts/release.sh v<version>` runs the checks locally and publishes nothing.

The owner's approval is a procedure, not a control: a tag push runs the workflow of the tagged commit, and this plan has no branch or tag rules to stop that. There is no changelog or compatibility table; the versions a release was built with are `gradle/libs.versions.toml` at its tag, and the history is the log.

A consumer needs:
- Kotlin at the version in `gradle/libs.versions.toml` on its build classpath (see `consumer-check/build.gradle.kts`); AGP's built-in Kotlin is too old.
- For published artifacts, the repository `https://maven.pkg.github.com/tutushubham/android-libs` with a token that has `read:packages` (`gpr.user`, `gpr.key` in the user-level `gradle.properties`, never in a repo). A consumer's CI also needs access granted in the package settings.
- Before anything is published, `includeBuild` of a local clone.

`consumer-check/` builds such a consumer in CI as a minified app, from Maven Local (also under a rehearsed release version) and from source. Every library has a public API dump in `<module>/api/`, and `check` fails when the API differs from it; after an intended API change run `./gradlew updateKotlinAbi` and commit the dump.

## Build and test
```
./gradlew build            # all modules: unit tests, Android Lint, ktlint, catalog APK
./gradlew :model:check     # one module alone, as CI does
./gradlew ktlintFormat     # fix style
```
Requires JDK 21 and the Android SDK (`ANDROID_HOME` set). The first test run downloads Robolectric's Android runtime (about 210 MB) and the screenshot renderer (about 115 MB).

## UI and screenshot tests
- Behaviour tests: apply `factory.ui-test`; Compose tests run on the JVM with Robolectric in `src/test`.
- Screenshot tests: apply `factory.screenshot` (apps only so far); `@PreviewTest` functions in `src/screenshotTest`, validated by `check`.
- After an intended visual change: `./gradlew :catalog:updateDebugScreenshotTestDefaultTestSuite`. Commit new reference images only after the owner has seen them.

## Guards
`check` fails on a rule break (`build-logic/src/main/kotlin/guards/`):
- `manifestGuard*`: a merged release manifest names only the permissions listed for its module in `ManifestGuard.ALLOWED`, so a library declares none; no accessibility service or Shizuku provider.
- `dependencyGuard*`: a module depends only on its own layer or lower; `testing` is test-only; an external dependency must be in an allowed group (AndroidX, JetBrains and a few others), and Hilt/Koin, ad, billing, analytics and network SDKs are not. `catalog` depends on every published library, which is how a permission from a library's dependencies is caught.
- `copyGuard`: no booster or alarm wording in string resources or in Kotlin and Java string literals of production sources.

`./gradlew -p build-logic test` runs ktlint on `build-logic`, each guard against passing and violating fixtures, and `check` on a fixture build with a planted violation of each rule. A new module needs its layer in `DependencyGuard.LAYERS`.

## Adding a module
1. Add it to `settings.gradle.kts`; apply a library plugin and `factory.publish`; set no `version` (every module takes `libsVersion`); add it to `catalog`'s dependencies.
2. Add a README of its contract, tests, a catalog entry and one of its types in `consumer-check`.
3. CI picks it up from `./gradlew listModules`.
4. Add or update the module in the factory's `registry/modules.yml` (purpose, usage doc, version, maturity) so other apps can find it.

## Rules
Feature branches only. No app identity or Hilt/Koin in libraries. New dependencies are vetted first and recorded in `docs/tech-stack.md`. No secrets in the repo.
