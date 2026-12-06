package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints

/**
 * In tabletop posture (horizontal fold, half open) [top] fills the region above the fold and [bottom] the
 * region below it. If [top] does not fit above the fold at the current font scale, or the posture is anything
 * else, both are shown in one scrolling column instead, never shrunk or clipped (H5). To decide, [top] is
 * composed once more, hidden from accessibility and never placed, to measure it.
 */
@Composable
public fun TabletopLayout(
    top: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val margin = with(density) { DsTokens.spacing.m.toPx() }.toInt()
    val zone =
        info.fold
            ?.takeIf { info.posture == Posture.Tabletop && it.avoid && it.orientation == FoldOrientation.Horizontal }
            ?.localZones(origin, margin)
            ?.second
    SubcomposeLayout(modifier.onGloballyPositioned { origin = it.positionInWindow() }) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        if (zone != null) {
            val topRegion = zone.top.toInt().coerceIn(0, height)
            val bottomStart = zone.bottom.toInt().coerceIn(topRegion, height)
            val needed =
                subcompose("probe") { Box(Modifier.clearAndSetSemantics {}) { top() } }
                    .maxOfOrNull { it.measure(Constraints(maxWidth = width)).height } ?: 0
            if (needed <= topRegion) {
                val topPlaceable = subcompose("top") { Box { top() } }.map { it.measure(Constraints.fixed(width, topRegion)) }
                val bottomPlaceable =
                    subcompose("bottom") { Box { bottom() } }.map {
                        it.measure(
                            Constraints.fixed(
                                width,
                                height - bottomStart,
                            ),
                        )
                    }
                return@SubcomposeLayout layout(width, height) {
                    topPlaceable.forEach { it.placeRelative(0, 0) }
                    bottomPlaceable.forEach { it.placeRelative(0, bottomStart) }
                }
            }
        }
        val single =
            subcompose("single") {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    top()
                    bottom()
                }
            }.map { it.measure(constraints) }
        layout(width, height) { single.forEach { it.placeRelative(0, 0) } }
    }
}
