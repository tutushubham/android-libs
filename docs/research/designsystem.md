# designsystem: comparison with open-source libraries

For android-libs#18. Question: what would make `designsystem`, including its adaptive core, more robust or complete. Feature parity is not a goal. Checked 2026-12-13.

## 1. Compared

Licence, archive flag, last push and latest release are from the GitHub API for each repository. Spark, Orbit, Fluent and Now in Android were checked for licence and maintenance only; their component code and APIs were not read.

| Library | Licence | State | Relevance |
|---|---|---|---|
| [Compose Material 3 Adaptive](https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive) ([source](https://github.com/androidx/androidx)) | Apache-2.0 | Active; stable 1.3.0, 1.4.0-alpha03 | Posture, pane scaffolds, navigation suite (already a dependency) |
| [Accompanist adaptive](https://google.github.io/accompanist/adaptive/) ([source](https://github.com/google/accompanist)) | Apache-2.0 | Not archived, slow: release 0.37.3 (2025-04), last push 2025-08 | `TwoPane`, `FoldAwareColumn` |
| [Now in Android](https://github.com/android/nowinandroid) `core/designsystem` | Apache-2.0 | Active | A sample app's design system, not a published library |
| [Spark](https://github.com/leboncoin/spark-android) | MIT | Active; 5.2.0 (2026-12) | Branded component system |
| [Fluent UI Android](https://github.com/microsoft/fluentui-android) | MIT | Active; 0.3.17 (2026-11) | Branded component system |
| [Orbit Compose](https://github.com/kiwicom/orbit-compose) | MIT | Archived | Branded component system |

## 2. Architecture and API

- Posture: Material 3 Adaptive reports a list of hinges ([`Posture.hingeList`](https://developer.android.com/reference/kotlin/androidx/compose/material3/adaptive/Posture)); ours carries one `Fold?` (`AdaptiveInfo.kt:56`, `FoldProvider.kt:20`). Ours has a swappable `FoldProvider` for tests and a posture lab, and applies a safe-zone margin itself.
- Panes: `ListDetailPaneScaffold` and Accompanist `TwoPane` cover split layouts. Our `TwoPane` leaves list-detail navigation to Navigation 3 and keeps both slots composed; `HingeSafe` and `TabletopLayout` cover the single-content and top/bottom cases.
- Components: the compared systems are branded and much wider. Ours stays brand-neutral, takes every word from the app and adds only what Material 3 lacks.

## 3. Real gap

| Gap | Failure | Issue |
|---|---|---|
| Only the first fold of a window is read (`FoldProvider.kt:28-31`) | On a two-fold device, a flat first fold hides a half-open second one: content is drawn across it | #46 |

Not run on a two-fold device; it follows from the code.

Other defects found by reading are already filed: #23 (lists), #24 (cards, theme, colours, motion, sheet buttons), #25 (ad slot), #26 (other fold and lifecycle defects), #28 (catalog, screenshots), #30 (ABI check), #36 (phone run).

## 4. Not worth closing

| Gap | Reason |
|---|---|
| Replace our adaptive core with Material 3 Adaptive | Its posture does not remove the `FoldProvider`, safe-zone or `HingeSafe` work; a swap changes the public API for no user-visible gain today |
| Adopt Accompanist `TwoPane` or `FoldAwareColumn` | Slow maintenance; ours already covers the cases, including the 320dp stack fallback |
| List-detail scaffold, pane navigation, draggable pane divider | App-level navigation (Navigation 3); no screen needs a divider |
| Large and extra-large width classes (1200dp, 1600dp) | No layout behaves differently from Expanded |
| Badges or disabled state on `DsDestination` | No use yet; adding later is small |
| `EmptyState` does not scroll by itself (`EmptyState.kt:25-27`) | The caller can pass `Modifier.verticalScroll` |
| `TwoPane` and `TabletopLayout` need bounded size | Documented in their KDoc |
| Wider component set (text fields, chips, dialogs) | Material 3 has them; wrapping them adds API without behaviour |
| Contrast levels and wallpaper harmonisation of status colours | Fixed hues are deliberate (`Color.kt`); no requirement asks for contrast variants |

Unmeasured, so not filed: `SelectableList` adds one lazy item per row with a string key on every recomposition (`SelectableList.kt:104-167`). Measure a toggle with a few thousand rows before a screen ships a list that large.
