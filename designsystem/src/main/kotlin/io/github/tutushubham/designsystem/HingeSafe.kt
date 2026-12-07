package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntRect

/** The fold in the local coordinates of a [HingeSafe]: [bounds] of the fold, [safeZone] 16dp wider (H1). */
public class HingeSafeScope internal constructor(
    public val fold: Fold?,
    public val bounds: Rect?,
    public val safeZone: Rect?,
)

/**
 * Keeps [content] out of the fold's safe zone when the fold separates or occludes (H2): the content is laid out
 * in the larger free side. With no such fold the content fills the container. The scope gives the fold bounds
 * and safe zone in local coordinates for children that need them. Never assumes a 50/50 split.
 */
@Composable
public fun HingeSafe(
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    content: @Composable HingeSafeScope.() -> Unit,
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val fold = info.fold
    val margin = with(density) { DsTokens.spacing.m.toPx() }.toInt()
    val zones = fold?.localZones(origin, margin)
    val bounds = zones?.first
    val zone = zones?.second
    val scope = HingeSafeScope(fold, bounds, zone)
    val avoid = fold != null && fold.avoid && zone != null
    Layout(
        content = { Box { scope.content() } },
        modifier = modifier.onGloballyPositioned { origin = it.positionInWindow() },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        if (!avoid || zone == null || !constraints.hasBoundedWidth || !constraints.hasBoundedHeight) {
            val placeable = measurables.single().measure(constraints)
            return@Layout layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
        }
        val vertical = fold?.orientation == FoldOrientation.Vertical
        val before = (if (vertical) zone.left else zone.top).toInt().coerceIn(0, if (vertical) width else height)
        val afterStart = (if (vertical) zone.right else zone.bottom).toInt().coerceIn(0, if (vertical) width else height)
        val after = (if (vertical) width else height) - afterStart
        val useBefore = before >= after
        val regionStart = if (useBefore) 0 else afterStart
        val regionSize = if (useBefore) before else after
        val inner =
            if (vertical) {
                Constraints(maxWidth = regionSize, maxHeight = height, minWidth = regionSize, minHeight = constraints.minHeight)
            } else {
                Constraints(maxWidth = width, maxHeight = regionSize, minWidth = constraints.minWidth, minHeight = regionSize)
            }
        val placeable = measurables.single().measure(inner)
        layout(width, height) { if (vertical) placeable.placeRelative(regionStart, 0) else placeable.placeRelative(0, regionStart) }
    }
}

/** The fold bounds and its safe zone, translated from window pixels to a container whose window position is [origin]. */
internal fun Fold.localZones(
    origin: Offset,
    margin: Int,
): Pair<Rect, Rect> {
    fun IntRect.local() = Rect(left - origin.x, top - origin.y, right - origin.x, bottom - origin.y)
    return bounds.local() to safeZone(margin).local()
}
