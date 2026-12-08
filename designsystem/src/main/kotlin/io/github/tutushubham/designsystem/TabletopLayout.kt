package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/** A region beside a horizontal fold smaller than this is not worth splitting for. */
internal val MinRegion = 96.dp

private const val UNBOUNDED_FOR_SCROLL = 1 shl 16

/**
 * With a horizontal fold that separates or occludes (tabletop posture, or a flat dual screen), [top] fills the
 * region above the fold and [bottom] the region below it. Otherwise, or if [top] does not fit above the fold at
 * the current font scale, or either region is under 96dp, both are shown in one scrolling column, never shrunk
 * or clipped (H5). Folding and unfolding keeps the state of both.
 *
 * [top] gets its natural height, at the top of its region, and must not scroll itself. With [scrollBottom], [bottom] is scrolled by this layout; pass false when it
 * scrolls itself (a lazy list), and it gets a bounded height: its region, or in the column the height left under
 * [top] and at least half the layout. The layout itself needs a bounded height.
 */
@Composable
public fun TabletopLayout(
    top: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    scrollBottom: Boolean = true,
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val margin = with(density) { DsTokens.spacing.m.toPx() }.toInt()
    val minRegion = with(density) { MinRegion.roundToPx() }
    val fold = info.fold?.takeIf { it.avoid && it.orientation == FoldOrientation.Horizontal }
    BoxWithConstraints(modifier.onGloballyPositioned { origin = it.positionInWindow() }) {
        val height = constraints.maxHeight
        // One composition of each slot in every posture; only the measuring changes.
        Layout(
            content = {
                Box { top() }
                Box(if (scrollBottom) Modifier.verticalScroll(rememberScrollState()) else Modifier) { bottom() }
            },
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) { measurables, incoming ->
            val width = incoming.maxWidth
            val zone = fold?.localZones(origin, margin)?.second
            val topRegion = zone?.top?.toInt() ?: 0
            val bottomStart = zone?.bottom?.toInt() ?: 0
            val canSplit = zone != null && topRegion >= minRegion && height - bottomStart >= minRegion
            // At least the region high: it comes out exactly that high when the content fits.
            val topPlaceable =
                measurables[0].measure(
                    Constraints(minWidth = width, maxWidth = width, minHeight = if (canSplit) topRegion else 0),
                )
            val split = canSplit && topPlaceable.height <= topRegion
            val bottomConstraints =
                when {
                    split -> Constraints.fixed(width, height - bottomStart)
                    scrollBottom -> Constraints(minWidth = width, maxWidth = width, maxHeight = UNBOUNDED_FOR_SCROLL)
                    else -> Constraints.fixed(width, maxOf(height - topPlaceable.height, height / 2))
                }
            val bottomPlaceable = measurables[1].measure(bottomConstraints)
            val bottomY = if (split) bottomStart else topPlaceable.height
            layout(width, maxOf(height, bottomY + bottomPlaceable.height)) {
                topPlaceable.place(0, 0)
                bottomPlaceable.place(0, bottomY)
            }
        }
    }
}
