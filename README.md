# android-template

Reusable Android template for the AI factory: Kotlin + Jetpack Compose, one `app` module, one screen, one ViewModel, unit tests, ktlint and CI.

## Build and test
```
./gradlew build test lint
```
Requires JDK 21 and the Android SDK (`ANDROID_HOME` set). `build` includes `ktlintCheck`; fix style issues with `./gradlew ktlintFormat`. Versions and rationale: `docs/tech-stack.md`.

CI (`.github/workflows/ci.yml`) runs the same command on every pull request and on pushes to `main`.

## How factory agents use this template
1. Create a new project repo from this template (GitHub "Use this template" or copy the files), then rename the package `dev.aifactory.template`, `applicationId` and `namespace` in `app/build.gradle.kts`.
2. Work on a feature branch; never commit to `main`.
3. Before handing off or opening a PR, run `./gradlew build test lint` and record the result in the task issue. CI must be green.
4. Add dependencies only after the factory vetting check (license, maintenance, security, size); put versions in `gradle/libs.versions.toml` and record the choice in `docs/tech-stack.md`.
5. Never commit keystores, `local.properties` or secrets (git-ignored by default).
