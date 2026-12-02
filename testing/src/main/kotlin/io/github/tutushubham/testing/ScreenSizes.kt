package io.github.tutushubham.testing

import androidx.compose.ui.tooling.preview.Preview

/** A window size in dp that screen-level tests render at. */
public data class ScreenSize(
    public val widthDp: Int,
    public val heightDp: Int,
)

/** Compact, medium and expanded widths by three heights (app testing-strategy.md section 4). */
public val screenSizeMatrix: List<ScreenSize> =
    listOf(400, 610, 900).flatMap { width -> listOf(400, 500, 1000).map { height -> ScreenSize(width, height) } }

/** One preview per width class. Posture previews arrive with the design system's adaptive layer. */
@Preview(name = "compact", widthDp = 400, heightDp = 500, showBackground = true)
@Preview(name = "medium", widthDp = 610, heightDp = 500, showBackground = true)
@Preview(name = "expanded", widthDp = 900, heightDp = 500, showBackground = true)
public annotation class PreviewAdaptive
