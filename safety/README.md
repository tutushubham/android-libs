# safety

The only way to run a destructive or stopping action (requirement X10): preview, confirmation, protected list, history. It holds no UI and no text, and deletes nothing itself: the app's `action` does the work.

| Type | What it does |
|---|---|
| `ProtectedList` | The app's rule for keys (package, path) that are never touched |
| `Safety.preview(feature, keys)` | A `Preview` of the keys left after blank, repeated and protected ones are dropped |
| `Preview.confirm()` | A single-use `Confirmation`, once per preview; null when nothing is left or on a second call. Call it from the user's confirming tap only |
| `Safety.execute(confirmation, action)` | Checks protection again, runs `action`, records the outcome once. Null if the confirmation was already used |
| `HistoryStore(context)` | The local log: newest first, the latest 200 entries of the last 90 days. `clear()` deletes the log and nothing else; ask the user to confirm first |

`execute` records `Interrupted` when `action` throws and `Cancelled` when it is cancelled or every key became protected, with a count of 0. A history write that fails is ignored, so a finished action still returns its result.

A `ProtectedList` that cannot decide must throw or answer true: a key it lets through is acted on. Keys are compared as given, so a rule for paths must also cover parents and children.

The log is a file in the app's data; the app's backup rules decide whether it is backed up.
