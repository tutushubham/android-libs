# android-libs

Reusable Android libraries built by the AI factory. Each module is a separate Gradle project with its own version, tests and README, published as `io.github.tutushubham:<module>`. First consumer: [phone-optimizer](https://github.com/tutushubham/phone-optimizer).

Status: skeleton. Nothing is published or released yet. Board: https://github.com/users/tutushubham/projects/2

## Modules
| Module | Kind | Content |
|---|---|---|
| `model` | pure Kotlin | Shared types (`model/README.md`) |
| `designsystem` | Android library (L1) | Tokens, theme, status roles (`designsystem/README.md`) |
| `prefs` | Android library (L1) | Shared settings on DataStore (`prefs/README.md`) |
| `device` | Android library (L1) | Read-only battery, memory, display; system screens (`device/README.md`) |
| `haptics` | Android library (L2) | Haptics and completion sound that respect settings (`haptics/README.md`) |
| `feature-api` | Android library (L1) | Feature entries, registry and entitlements for an app shell (`feature-api/README.md`) |
| `access` | Special access: provider contract, manager, write-settings and usage-access providers | Special access: provider contract, manager, write-settings and usage-access providers |
| `testing` | Android library, test-only | Test helpers (`testing/README.md`) |
| `catalog` | sample app, not published | One row or screen per library |
| `build-logic` | included build | Convention plugins: `factory.jvm-library`, `factory.android-library`, `factory.android-app`, `factory.compose`, `factory.publish` |

Layout, dependency rules, versioning and publishing are decided in phone-optimizer's `docs/architecture.md` (sections 2 and 3) and `docs/testing-strategy.md`.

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
- `manifestGuard*`: no Play-problematic permission or accessibility service in a merged manifest; `INTERNET` and `AD_ID` only in `ads-admob`.
- `dependencyGuard*`: a module depends only on its own layer or lower; `testing` is test-only; no Hilt/Koin, ad, billing, analytics or network SDK.
- `copyGuard`: no booster or alarm wording in string resources.

`./gradlew -p build-logic test` runs each guard against a passing and a violating fixture project. A new module needs its layer in `DependencyGuard.LAYERS`.

## Adding a module
1. Add it to `settings.gradle.kts`; apply a library plugin and `factory.publish`; set `version`.
2. Add a README of its contract, tests and a catalog entry.
3. CI picks it up from `./gradlew listModules`.
4. Add or update the module in the factory's `registry/modules.yml` (purpose, usage doc, version, maturity) so other apps can find it.

## Rules
Feature branches only. No app identity or Hilt/Koin in libraries. New dependencies are vetted first and recorded in `docs/tech-stack.md`. No secrets in the repo.
