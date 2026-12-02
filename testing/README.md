# testing

Test-only helpers for consumers of these libraries: use as `testImplementation`. Today: a fixed `testInstant` and `testMeasurement`, `screenSizeMatrix` (nine window sizes) and the `@PreviewAdaptive` multi-preview. Fakes, rules and postures arrive with the modules that need them.

Test: `./gradlew :testing:check`.
