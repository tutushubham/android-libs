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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp

private val MinPane = 320.dp

/**
 * Two panes side by side. A fold that separates or occludes sets the boundary: the panes end and start at the
 * fold's safe zone, never a 50/50 guess. Without such a fold the split is by width, the first pane taking 40%
 * but at least 320dp. If either pane would be under 320dp, the panes stack, first above second, each in half
 * the height; with a fold, the stack stays on its wider side, even if that side is under 320dp. Each pane has 24dp gutters and, with [scrollPanes], its own vertical scroll; pass false for
 * panes that scroll themselves (lazy lists). Screen readers read the first pane, then the second.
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
    val zone =
        info.fold
            ?.takeIf { it.avoid && it.orientation == FoldOrientation.Vertical }
            ?.localZones(origin, margin)
            ?.second
    Layout(
        content = {
            Pane(index = 0f, scroll = scrollPanes, content = first)
            Pane(index = 1f, scroll = scrollPanes, content = second)
        },
        modifier = modifier.onGloballyPositioned { origin = it.positionInWindow() },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val split =
            if (zone != null) {
                zone.left.toInt() to zone.right.toInt()
            } else {
                val firstWidth = (width * 2 / 5).coerceAtLeast(minPane)
                firstWidth to firstWidth
            }
        val firstWidth = split.first.coerceIn(0, width)
        val secondStart = split.second.coerceIn(0, width)
        val secondWidth = width - secondStart
        if (firstWidth >= minPane && secondWidth >= minPane) {
            val a =
                measurables[0].measure(
                    androidx.compose.ui.unit.Constraints
                        .fixed(firstWidth, height),
                )
            val b =
                measurables[1].measure(
                    androidx.compose.ui.unit.Constraints
                        .fixed(secondWidth, height),
                )
            layout(width, height) {
                a.placeRelative(0, 0)
                b.placeRelative(secondStart, 0)
            }
        } else {
            // Stacked panes still may not cross a fold (H2): with one, they use its wider side.
            val onSecondSide = zone != null && secondWidth > firstWidth
            val stackStart = if (onSecondSide) secondStart else 0
            val stackWidth =
                when {
                    zone == null -> width
                    onSecondSide -> secondWidth
                    else -> firstWidth
                }
            val half = height / 2
            val a =
                measurables[0].measure(
                    androidx.compose.ui.unit.Constraints
                        .fixed(stackWidth, half),
                )
            val b =
                measurables[1].measure(
                    androidx.compose.ui.unit.Constraints
                        .fixed(stackWidth, height - half),
                )
            layout(width, height) {
                a.placeRelative(stackStart, 0)
                b.placeRelative(stackStart, half)
            }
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
