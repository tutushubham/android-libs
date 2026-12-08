package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MinPane = 320.dp

/**
 * Two panes side by side. A fold that separates or occludes sets the boundary, never a 50/50 guess: with a
 * vertical fold the panes end and start at its safe zone; with a horizontal one the first pane is above it and
 * the second below. Without a fold the split is by width, the first pane taking 40% but at least 320dp. If
 * either side-by-side pane would be under 320dp, the panes stack, first above second, each in half the height;
 * with a vertical fold the stack stays on its wider side, even if that side is under 320dp. The first pane is on
 * the start side, so on the right in right-to-left. Each pane has 24dp gutters and, with [scrollPanes], its own
 * vertical scroll; pass false for panes that scroll themselves (lazy lists). Needs a bounded size. Screen readers
 * read the first pane, then the second.
 *
 * Which pane is shown when only one fits (list-detail on a phone) is Navigation 3's job, not this layout's.
 */
@Composable
public fun TwoPane(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    scrollPanes: Boolean = true,
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val margin = with(density) { DsTokens.spacing.m.toPx() }.toInt()
    val minPane = with(density) { MinPane.roundToPx() }
    val minRegion = with(density) { MinRegion.roundToPx() }
    val fold = info.fold?.takeIf { it.avoid }
    Layout(
        content = {
            Pane(index = 0f, scroll = scrollPanes, content = first)
            Pane(index = 1f, scroll = scrollPanes, content = second)
        },
        modifier = modifier.onGloballyPositioned { origin = it.positionInWindow() },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val rtl = layoutDirection == LayoutDirection.Rtl
        val zone = fold?.localZones(origin, margin)?.second

        // Offsets below are physical, like the fold's, so panes are placed with place, not placeRelative.
        fun pane(
            index: Int,
            x: Int,
            y: Int,
            paneWidth: Int,
            paneHeight: Int,
        ) = Triple(measurables[index].measure(Constraints.fixed(paneWidth, paneHeight)), x, y)

        fun result(vararg panes: Triple<Placeable, Int, Int>) =
            layout(width, height) { panes.forEach { (placeable, x, y) -> placeable.place(x, y) } }

        var areaTop = 0
        var areaHeight = height
        if (zone != null && fold.orientation == FoldOrientation.Horizontal && zone.bottom > 0 && zone.top < height) {
            val above = zone.top.toInt().coerceIn(0, height)
            val belowStart = zone.bottom.toInt().coerceIn(0, height)
            val below = height - belowStart
            if (above >= minRegion && below >= minRegion) {
                return@Layout result(pane(0, 0, 0, width, above), pane(1, 0, belowStart, width, below))
            }
            // One side is a sliver: lay out as usual inside the other.
            if (below > above) areaTop = belowStart
            areaHeight = maxOf(above, below)
        }
        val hinge = zone?.takeIf { fold.orientation == FoldOrientation.Vertical && it.right > 0 && it.left < width }
        val noFoldFirst = (width * 2 / 5).coerceAtLeast(minPane).coerceAtMost(width)
        val leftWidth = hinge?.left?.toInt()?.coerceIn(0, width) ?: if (rtl) width - noFoldFirst else noFoldFirst
        val rightStart = hinge?.right?.toInt()?.coerceIn(0, width) ?: leftWidth
        val rightWidth = width - rightStart

        if (leftWidth >= minPane && rightWidth >= minPane) {
            val firstIndex = if (rtl) 1 else 0
            result(
                pane(firstIndex, 0, areaTop, leftWidth, areaHeight),
                pane(1 - firstIndex, rightStart, areaTop, rightWidth, areaHeight),
            )
        } else {
            // Stacked panes still may not cross a fold (H2): with one, they use its wider side.
            val onRight = hinge != null && if (rtl) rightWidth >= leftWidth else rightWidth > leftWidth
            val stackStart = if (onRight) rightStart else 0
            val stackWidth =
                when {
                    hinge == null -> width
                    onRight -> rightWidth
                    else -> leftWidth
                }
            val half = areaHeight / 2
            result(
                pane(0, stackStart, areaTop, stackWidth, half),
                pane(1, stackStart, areaTop + half, stackWidth, areaHeight - half),
            )
        }
    }
}

@Composable
private fun Pane(
    index: Float,
    scroll: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .semantics {
                    isTraversalGroup = true
                    traversalIndex = index
                }.fillMaxSize()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(DsTokens.spacing.l),
    ) { content() }
}
