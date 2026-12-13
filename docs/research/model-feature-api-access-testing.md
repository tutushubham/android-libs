# `model`, `feature-api`, `access`, `testing`: review against open source

For android-libs#20. Checked 2026-12-13. Goal: fewer failures for the apps that use these modules, not feature parity. No dependency is proposed.

## Compared

Licence, last push and latest release are from each repository's GitHub page or API. "Active" means pushed within the last three months.

| Library | For | Licence | State |
|---|---|---|---|
| [Accompanist permissions](https://github.com/google/accompanist) | `access` | Apache-2.0 | Last commit 2025-08, release 0.37.3 (2025-04); permission API still [experimental](https://github.com/google/accompanist/blob/main/permissions/README.md) |
| [XXPermissions](https://github.com/getActivity/XXPermissions) | `access` | Apache-2.0 | Release 28.3 (2026-06); covers special accesses, usage access among them |
| [PermissionX](https://github.com/guolindev/PermissionX) | `access` | Apache-2.0 | Quiet: last commit 2024-08 |
| [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) | `access` (elevated) | MIT | Active (2026-11); last tagged release 2022-10 |
| [Circuit](https://github.com/slackhq/circuit) | `feature-api` | Apache-2.0 | Active; 0.40.0 (2026-12) |
| [Decompose](https://github.com/arkivanov/Decompose) | `feature-api` | Apache-2.0 | Active; 3.7.0 (2026-12) |
| [Navigation 3 recipes](https://github.com/android/nav3-recipes) | `feature-api` | Apache-2.0 | Active; 1.2.0 (2026-10) |
| [kotlin-result](https://github.com/michaelbull/kotlin-result) | `model` | ISC | Active (2026-07); 2.3.1 (2026-03) |
| [Now in Android](https://github.com/android/nowinandroid) (`core:testing`) | `testing` | Apache-2.0 | Active; a sample app, not a published library |
| [Roborazzi](https://github.com/takahirom/roborazzi) | `testing` | Apache-2.0 | Active; 1.82.0 (2026-12) |
| [Turbine](https://github.com/cashapp/turbine) | `testing` | Apache-2.0 | Active; 1.2.1 (2025-06) |

## Architecture and API

The shape holds up. `model` is small and dependency free; `feature-api` leaves the back stack with the app, as Navigation 3 intends, where Circuit and Decompose would replace that layer; `access` covers what permission libraries mostly do not (one observable state per access, no permission declared by the library, an `Unavailable` answer for a build without it). Adopting any of them would cost more than it removes.

## Real gaps

| Gap | Evidence | Issue |
|---|---|---|
| Partial photo and video access has no state | `model/.../Access.kt:7`; [Android 14 selected photos](https://developer.android.com/about/versions/14/changes/partial-photo-video-access) | #47 |
| A double tap pushes the same screen twice | `FeatureNavigator.kt:28-30`; Circuit and Decompose (`pushNew`) guard it. Not reproduced on a phone | #48 |
| No contract check for a feature's routes | `FeatureRegistry.kt:17-20` checks ids only; a bad key fails at state save or when drawn | #49 |
| The access fake cannot show the unhappy states | `testing/.../Fakes.kt:67-89` | #51 |

## Not worth closing

| Gap | Why not |
|---|---|
| Runtime permissions and request launching | Already open: #30 (ARC-04) |
| Closed `AccessId`; ABI checks; fold density; `testing`'s wide dependencies | Already open: #30 |
| Refresh on resume done by the library (as Accompanist does) | Three lines in the screen (`catalog/.../AccessScreen.kt:28-30`), documented in `access/README.md`; would add a lifecycle and Compose dependency to `access` |
| Watching for the grant while the user is still in settings, or returning them automatically | Background polling for a small gain; refresh on return is enough |
| Vendor-specific settings intents | A table to maintain per vendor; `usageAccess` already falls back to the list page and `request()` reports failure |
| Shizuku inside `access` | Belongs in a separate elevated provider, so ordinary builds carry no trace; use Shizuku-API there |
| `back()` called twice pops two screens | The navigator cannot tell which screen called; the root is already protected (`FeatureNavigator.kt:33`) |
| Deep links, several back stacks, results between screens | The app owns the back stack |
| Typed errors in `ActionResult` (as in kotlin-result) | No library builds an `ActionResult` yet; decide the failure detail with the first feature that needs it |
| Font scale, right-to-left and window size overrides, flow test helpers, screenshot tooling in `testing` | Compose's test APIs, Turbine and the screenshot tools do this; apps use them directly (not re-checked in their docs) |

Not verified: behaviour of the compared libraries beyond the pages linked, and nothing was run on a device.
