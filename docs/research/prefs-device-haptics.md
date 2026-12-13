# prefs, device and haptics against open-source libraries (#19)

Checked 2026-12-13. Licence and activity come from the GitHub repository (GitHub API) or the AndroidX page linked. "Unverified" means the claim was not checked at its source. Nothing was run on a phone.

## Result

One gap worth closing: #50. The three modules are thin layers over platform and AndroidX APIs; no third-party library is a better base.

## prefs

| Library | Licence | Maintenance | What it offers |
|---|---|---|---|
| [AndroidX DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) (our base) | Apache-2.0 ([source](https://github.com/androidx/androidx)) | 1.3.0 stable; page updated 2026-10-21 | Transactional async storage |
| [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings) | Apache-2.0 | 1.3.0 (2024-11); last push 2025-09 | Key-value wrapper, multiplatform, coroutine APIs, DataStore backend |
| [flow-preferences](https://github.com/tfcporciuncula/flow-preferences) | Apache-2.0 | 1.9.1 (2023-04); last push 2023-10 | Flows over SharedPreferences |
| [ComposePreference](https://github.com/zhanghai/ComposePreference) | Apache-2.0 | 2.2.0 (2026-03); last push 2026-11 | Compose settings-screen rows, custom data source |

The first three are generic key-value stores. `prefs` is a typed contract for the few settings every app shares, with a fake in `testing`; a wrapper would add a dependency and remove nothing.

**Gap (#50):** the store file (`prefs/src/main/kotlin/io/github/tutushubham/prefs/DataStoreSettingsRepository.kt:17-20`) holds preferences and install state together. [Auto Backup](https://developer.android.com/identity/data/autobackup) includes app files by default, so `onboardingDone` and `adsConsentShown` return on a new phone, and `prefs/README.md` does not say so.

## device

| Library | Licence | Maintenance | What it offers |
|---|---|---|---|
| [AndroidUtilCode](https://github.com/Blankj/AndroidUtilCode) | Apache-2.0 | 1.31.1 (2022-10); last push 2024-08 | Large utility set, including device and settings helpers (contents unverified) |
| [device-year-class](https://github.com/facebookarchive/device-year-class) | BSD per its README | Archived; last push 2020-02 | Ranks a phone by hardware age |
| [core-performance](https://developer.android.com/jetpack/androidx/releases/core) | Apache-2.0 ([source](https://github.com/androidx/androidx)) | 1.0.0 stable | Media Performance Class (API unverified) |

None replaces a reader that keeps "not reported" apart from a value (`device/src/main/kotlin/io/github/tutushubham/device/Battery.kt:93-145`). The usage-access page missing on some phones is already handled by falling back to the app list (`access/src/main/kotlin/io/github/tutushubham/access/SystemAccess.kt:52-53`).

## haptics

| Library | Licence | Maintenance | What it offers |
|---|---|---|---|
| [HapticFeedbackConstantsCompat](https://developer.android.com/reference/androidx/core/view/HapticFeedbackConstantsCompat) (`androidx.core`) | Apache-2.0 ([source](https://github.com/androidx/androidx)) | Since 1.11.0; core 1.19.1 stable (2026-09) | All platform constants with documented fallbacks |

A GitHub repository search for third-party haptic libraries returned nothing to compare; this is not proof that none exists. The compat class solves fallbacks below API 34. `haptics` already does that for its six events at minSdk 31 (`haptics/src/main/kotlin/io/github/tutushubham/haptics/Feedback.kt:81-93`). Its fallbacks for the toggles differ (`CONTEXT_CLICK` for both; the compat class uses `CLOCK_TICK` for off), which is a matter of taste.

## Not worth closing

| Gap | Reason |
|---|---|
| App-specific keys, reset, or an open `Settings` type in `prefs` | An app uses its own DataStore; the shape of `Settings` is already in #30 |
| Multi-process or multiplatform storage | No app runs a second process or targets another platform |
| Defaults shown while the file cannot be read | Deliberate since #29 and documented in `prefs/README.md` |
| Plug type, current, time to full, thermal status | No app asks for them yet; each is a small addition when one does |
| Advertised RAM (API 34) beside total RAM | `totalBytes` is what Android reports; add it when a screen needs the marketed size |
| Display size follows the mode, not rotation; one read, not a flow (`Display.kt:29-31`) | It describes the panel; layout uses window metrics |
| Opening more settings screens | Add one entry to `SystemScreen` when a feature needs it |
| Drag, gesture and keyboard haptics; custom vibration patterns | No event in the library's scope needs them; patterns would need the `VIBRATE` permission |
| A Compose helper for `Haptics(view)` | Two lines at the call site, and it would add Compose to `haptics` |
