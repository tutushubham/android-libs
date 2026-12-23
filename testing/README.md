# testing

Test-only helpers for consumers of these libraries: use as `testImplementation`. It depends on `model`, `designsystem`, `haptics`, `device`, `access`, `prefs` and `media` (which brings `safety`), and hands them on. `FakeAccessProvider` and `verifyAccessProviderContract` are the test fixtures of `access`, and `FakeSystemScreens` of `device`: a test that needs only those can use `testImplementation(testFixtures(...))`.

| Helper | Use |
|---|---|
| `testInstant`, `testMeasurement(...)` | A fixed time and a measurement taken at it |
| `screenSizeMatrix` | Nine window sizes (three widths by three heights) |
| `@PreviewAdaptive` | One preview per width class |
| `bookFold(...)`, `tabletopFold(...)` | Simulated half-open hinges |
| `AdaptiveCase`, `adaptiveMatrix` | Every flat size, plus book and tabletop at 610 and 900dp wide. Fold bounds are pixels at `density` (default 1) |
| `InMemorySettingsRepository` | `SettingsRepository` with nothing on disk |
| `FakeBatteryReader` | `BatteryReader` whose status the test sets |
| `FakeSystemScreens` | `SystemScreens` with only the available screens; `opened` records what was opened |
| `RecordingHaptics` | `Haptics` that records instead of vibrating |
| `FakeAccessProvider` | `AccessProvider` whose answer the test sets with `granted` or `platformState` (any `AccessState`), seen after `refresh`; `opensSettings = false` makes `request()` fail |
| `FakeMediaSource`, `testMediaItem(...)` | `MediaSource` over albums the test sets and changes |
| `FakeMediaRemover` | `MediaRemover` over a `FakeMediaSource`, through `Safety`; items in `failing` stay, items in `unverified` are reported unknown |
| `verifyAccessProviderContract(...)` | Contract check for an `AccessProvider` implementation |

Test: `./gradlew :testing:check`.
