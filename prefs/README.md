# prefs

Settings every app shares, stored with DataStore.

| API | Use |
|---|---|
| `SettingsRepository(context)` | The stored repository |
| `settings: Flow<Settings>` | Theme mode, haptics (default on), sound (default off), onboarding done, ads consent shown |
| `set...` | Suspend setters |

A corrupt or unreadable file gives the defaults. For tests use `InMemorySettingsRepository` from `testing`.
