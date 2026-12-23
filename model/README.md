# model

Pure Kotlin types shared by the libraries and apps. No Android dependency, no dependency on other modules.

| Type | Contract |
|---|---|
| `AccessId`, `AccessState` | A special access (constants for the known ones; an app may add its own) and its current state |
| `FeatureId` | Non-blank identifier chosen by the app |
| `Measurement`, `Source` | A value always carries its source and time |
| `ActionResult`, `ActionStatus` | How an action ended; `measured == null` means no measurable change. `Unverified`: what was done could not be checked |
| `HistoryEntry` | One local action-log entry |

Test: `./gradlew :model:check`.
