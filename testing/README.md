# testing

Test-only helpers for consumers of these libraries: use as `testImplementation`. Today: a fixed `testInstant` and `testMeasurement`, `screenSizeMatrix` (nine window sizes) and the `@PreviewAdaptive` multi-preview. Fakes, rules and postures arrive with the modules that need them.

Test: `./gradlew :testing:check`.

Adaptive helpers: `bookFold`, `tabletopFold` (simulated hinges), `AdaptiveCase` and `adaptiveMatrix` (every flat size, plus book and tabletop at 610 and 900dp wide). `testing` depends on `designsystem` for these.
