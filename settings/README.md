# settings

The Settings, Help and About screens (requirements X3, X4, X5). Generic labels are string resources here (override `factory_settings_*` to change them); everything about the app comes from the app. No top bar and no navigation: the app supplies both, so its list-detail scenes work on wide screens.

| Type | What it is |
|---|---|
| `SettingsScreen` | Theme, haptics and sound, stored through `prefs`; `wallpaperColors = true` adds the "Use wallpaper colors" switch; Help and About rows; three optional `SettingsSection`s for the app: `access`, `privacy` (the privacy-options entry, such as ad choices), `data` |
| `SettingsRow` | The row for an app's section |
| `ThemeMode.isDark()` | Turns the stored theme into what `DsTheme` takes |
| `helpTopics(registry, extra)`, `HelpList`, `HelpDetail` | One topic per `FeatureEntry`, plus the app's guides; `HelpTopic.id` is what a feature's help button opens |
| `AboutScreen(AboutInfo, ...)` | Version (copyable), maker, contact, privacy text and policy button, licences; splits around a fold |

```kotlin
val repository = remember(context) { SettingsRepository(context) }
SettingsScreen(repository, onHelp = { ... }, onAbout = { ... },
    access = SettingsSection("Access") { SettingsRow("Permission manager", onClick = { ... }) })
```

The app must apply the theme itself, fill `AboutInfo.contact` before a release, keep `AboutInfo.privacy` true to its manifest, and collect the licences. Not here: the permission manager, the history screen. Applying the wallpaper choice is the app's: `DsTheme(dynamicColor = settings.wallpaperColors)`.
