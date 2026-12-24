# designsystem

Brand-neutral Material 3 tokens and theme (layer L1). No app text, no branding, no DI, no permissions; the public API uses only stable Material 3 APIs.

| API | Contract |
|---|---|
| `DsTheme(colorScheme, darkTheme, dynamicColor, typography, shapes, statusColors, spacing, reducedMotion, gradient, content)` | Wraps `MaterialTheme`. The app passes its brand scheme and, if it has one, its `gradient`; with `dynamicColor` the wallpaper scheme replaces both |
| `DsGradient(top, bottom)`, `dsGradient(scheme)`, `ScreenBackground { }` | A soft glow from the top centre, by default the background tinted with primary. It paints behind its own content only, so wrap a screen's content, not `AdaptiveScaffold`. An app passing its own pair checks text contrast on `top` itself |
| `Tile(onClick) { }` | Contained card on the background; with `onClick` the whole tile is one button of at least 48dp |
| `HeroNumber(value, label, unit)` | The one big number of a screen, read as one item; wraps at large text |
| `DsTokens.numbers` (`DsNumberStyles`: `hero`, `large`, `medium`) | Light-weight tabular figures on the theme's typography |
| `dsFillSpec()` | A gauge or chart fills once on arrival; at once when animations are off |
| `RingGauge(rings, center)`, `GaugeRing(label, fraction, valueText, color)` | 1 to 3 concentric rings (first outermost) with a legend; one screen reader stop reading centre and legend. A null fraction draws no ring. Rows with bars above 1.3 font scale or when narrow |
| `Sparkline(values, contentDescription)` | Readings in order from the start side; null leaves a gap. The description is the chart's only words |
| `BarChart(bars)`, `Bar(label, value, valueText)` | Zero-based bars with labels, read as one stop with every label and value; rows above 1.3 font scale or when narrow. Every chart fills once on arrival |
| `neutralColorScheme(darkTheme)` | Slate scheme for previews, the catalog and tests only |
| `StatusColors`, `LightStatusColors`, `DarkStatusColors` | Roles `ok`, `caution`, `blocked`, each with on-colour and container pair; always show with an icon and text (A6) |
| `DsSpacing` (xs 4, s 8, m 16, l 24, xl 32, `touchTarget` 48) | 4dp grid |
| `DsShapes` | Shape scale XS 4dp to XL 28dp |
| `DsTypography`, `DsTabularFigures` | M3 scale; semibold `titleMedium` and `headlineSmall`; tabular figures on `displaySmall` |
| `systemReducedMotion()`, `dsSpatialSpec()`, `dsEffectsSpec()` | Springs from `MaterialTheme.motionScheme`; when animations are off, followed live, movement snaps and effects take a 100 ms fade (A5) |
| `DsTokens.status`, `.spacing`, `.reducedMotion`, `.gradient` | Read what `DsTheme` provides |
| `SourceLabel(source, text)` | Reported / Measured / Estimate, or null for "not reported"; words are `ds_source_*` strings |
| `StateCard(state, title, body, stateLabel, actions)` | `CardState` Granted / Needed / Unavailable / Blocked / Off by icon and word. `Needed` is for what is required to go on; `Off` is the neutral state for an optional access skipped or denied. Word and title read as one heading; actions wrap |
| `ResultCard(rows, title)`, `ResultRow` | Label, value and `SourceLabel` per row, read as one item; a "Not reported" value without a source is shown once |
| `LockedBadge(text)` | An item that cannot be selected, with the reason |
| `EmptyState(title, reason, action)` | Nothing found: what, why, next step |
| `SelectableList(groups, selected, onSelectionChange, row, totals, readOnly, state, contentPadding)`, `SelectableGroup`, `SelectableItem` | Grouped list; group checkbox selects unlocked rows only; a locked row shows its reason and is disabled. A locked key passed in `selected` shows unticked, is left out of every emitted set, and is reported by one `onSelectionChange` call without it. Group headers show "N of M selected" and collapse; `readOnly` dims and disables selection. Remove keys that leave the list from `selected` yourself |
| `ConfirmSheet(verb, summary, onConfirm, onDismiss, notAffected, undoNote)`, `ConfirmSheetContent` | Final confirmation; Cancel first, confirm button repeats the verb. In a bounded height the text scrolls with the buttons pinned below it (under a scrolling parent it takes its full height); the sheet opens fully expanded; `onConfirm` fires at most once per action and the button is then disabled. The sheet uses an experimental Material 3 API internally, so callers need no opt-in |
| `AdSlotFrame(modifier, label, content)` | Outline, label top-start, content slot; zero size when `content` is null, emits nothing or measures zero height; `content` may emit several nodes (laid out in a `Column`). With an ad it draws its own 24dp top clearance (AS3), so place it last and outside `spacedBy`; gutters come from the pane. The frame is one focus target read as "Advertisement"; a clickable creative stays its own stop. Measures under unbounded width. No ad type |
| `AdaptiveInfo.of(width, height, fold)`, `rememberAdaptiveInfo()` | `WidthClass`, `HeightClass`, `Posture` (Flat, Book, Tabletop) and the `Fold`; classes per ux-flows 6.1 |
| `FoldProvider`, `WindowFoldProvider`, `MutableFoldProvider`, `LocalFoldProvider` | The one posture input. The default reads `androidx.window`; tests and the posture lab provide a `MutableFoldProvider`. The live path `WindowInfoTracker` -> `WindowFoldProvider` is not verified on a device; only the `toFold()` mapping is unit-tested (check tracked on tutushubham/phone-optimizer#33) |
| `HingeSafe(modifier, info) { }` | Lays content out in the larger side of a separating or occluding fold, never across the safe zone (fold bounds plus 16dp); the scope gives bounds and safe zone in local coordinates |
| `TwoPane(first, second, info, scrollPanes)` | A separating fold is the boundary: side by side at a vertical one, above and below a horizontal one; else 40% / 60% by width; stacks (halves) if a side-by-side pane would be under 320dp, on the fold's wider side when there is one; first pane on the start side; 24dp gutters; needs a bounded size |
| `TabletopLayout(top, bottom, info, scrollBottom)` | Top above and bottom below a separating horizontal fold, else one scrolling column; state is kept across folding; `top` must not scroll itself; pass `scrollBottom = false` for a lazy list |
| `AdaptiveScaffold(destinations, selected, onSelect, info)`, `DsDestination`, `navigationFor(info)` | Navigation bar on compact width, rail from medium; uses `NavigationSuiteScaffold` |

Every `ds_` string can be overridden by the app. Each component has a preview and screenshot in the catalog (`Components` screen) and Compose tests for words, semantics and 200% font.

Tests: `./gradlew :designsystem:check` (contrast of the status pairs and the scheme pairs, surface roles included, theme behaviour under Robolectric).
