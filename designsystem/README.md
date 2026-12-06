# designsystem

Brand-neutral Material 3 tokens and theme (layer L1). No app text, no branding, no DI, no permissions; the public API uses only stable Material 3 APIs. Components arrive in later cards and are listed here as they land.

| API | Contract |
|---|---|
| `DsTheme(colorScheme, darkTheme, dynamicColor, typography, shapes, statusColors, spacing, reducedMotion, content)` | Wraps `MaterialTheme`. The app passes its brand scheme; with `dynamicColor` the wallpaper scheme replaces it |
| `neutralColorScheme(darkTheme)` | Slate scheme for previews, the catalog and tests only |
| `StatusColors`, `LightStatusColors`, `DarkStatusColors` | Roles `ok`, `caution`, `blocked`, each with on-colour and container pair; always show with an icon and text (A6) |
| `DsSpacing` (xs 4, s 8, m 16, l 24, xl 32, `touchTarget` 48) | 4dp grid |
| `DsShapes` | Shape scale XS 4dp to XL 28dp |
| `DsTypography`, `DsTabularFigures` | M3 scale; semibold `titleMedium` and `headlineSmall`; tabular figures on `displaySmall` |
| `systemReducedMotion()`, `dsSpatialSpec()`, `dsEffectsSpec()` | Springs from `MaterialTheme.motionScheme`; a 100 ms fade when animations are off (A5) |
| `DsTokens.status`, `.spacing`, `.reducedMotion` | Read what `DsTheme` provides |

Tests: `./gradlew :designsystem:check` (contrast of every status and scheme pair, theme behaviour under Robolectric).
