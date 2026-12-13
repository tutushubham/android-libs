# prefs

Settings every app shares, stored with DataStore.

| API | Use |
|---|---|
| `SettingsRepository(context)` | The stored repository |
| `settings: Flow<Settings>` | Theme mode, haptics (default on), sound (default off), onboarding done, ads consent shown |
| `set...` | Suspend setters. They throw `IOException` when the file cannot be written: catch it |

A corrupt file is replaced with the defaults. While the file cannot be read, `settings` shows the defaults and reads again every second. For tests use `InMemorySettingsRepository` from `testing`.
