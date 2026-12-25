# device

Read-only device information. No permissions. A value the phone does not report is null, never guessed.

| API | Use |
|---|---|
| `BatteryReader(context).battery()` | Flow of `BatteryStatus`, updating while collected; includes battery saver on or off |
| `MemoryReader(context).read()` | Total and available RAM, low-memory flag |
| `StorageReader(context).read()` | Total and available internal storage (`StatFs` on the data volume); null when not reported |
| `DisplayInfoReader(context).read()` | Default display mode and density |
| `SystemScreens(context).open(screen)` | Opens a system settings screen; false if this phone has none |

`SystemScreens(context)` holds `context`: when it is an Activity, keep the result no longer than the Activity (not in a ViewModel or singleton).

For tests use `FakeBatteryReader` and `FakeSystemScreens` from `testing`.
