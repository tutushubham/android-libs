package io.github.tutushubham.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlin.math.PI

/**
 * One ring of a [RingGauge]. [fraction] is 0 to 1 of a reported or measured number; null draws no ring, and
 * [valueText] then says so.
 */
@Immutable
public data class GaugeRing(
    val label: String,
    val fraction: Float?,
    val valueText: String,
    val color: Color,
)

/** Where an arc with round caps starts and how far it sweeps, so that caps included it covers the fraction. */
internal data class Arc(
    val start: Float,
    val sweep: Float,
    val round: Boolean,
)

private const val TOP = -90f
private const val FULL = 360f

/** [cap] is the angle one round cap adds. An arc too short for two caps has flat ends; 0 draws nothing. */
internal fun arcOf(
    fraction: Float,
    cap: Float,
): Arc? {
    val angle = fraction.coerceIn(0f, 1f) * FULL
    return when {
        angle <= 0f -> null
        angle >= FULL -> Arc(TOP, FULL, round = true)
        angle <= 2 * cap -> Arc(TOP, angle, round = false)
        else -> Arc(TOP + cap, angle - 2 * cap, round = true)
    }
}

private val RingWidth = 12.dp
private val RingGap = 6.dp
private val GaugeSize = 240.dp
private const val MAX_RINGS = 3
private val SmallestPart = 2.dp

/**
 * Up to three concentric rings, the first outermost, around [center], with a legend under them. The whole
 * gauge is one screen reader stop that reads [center] and the legend. At large text, or where the rings do not
 * fit, it shows rows with bars instead. Keep [center] to a number and a short label: it sits inside the inner
 * ring. It measures its own width, so it cannot be asked for intrinsic sizes (`IntrinsicSize`).
 */
@Composable
public fun RingGauge(
    rings: List<GaugeRing>,
    modifier: Modifier = Modifier,
    center: @Composable () -> Unit = {},
) {
    require(rings.size in 1..MAX_RINGS) { "A RingGauge has 1 to $MAX_RINGS rings, not ${rings.size}" }
    val progress = arrivalProgress()
    val largeText = LocalDensity.current.fontScale > ROWS_FONT_SCALE
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.TopCenter,
    ) {
        val diameter = min(maxWidth, GaugeSize)
        if (largeText || diameter < GaugeSize * 0.8f) {
            GaugeRows(rings, progress, center, Modifier.rowsWidth(constraints.hasBoundedWidth))
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
            ) {
                Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
                    Rings(rings, progress)
                    val inner = diameter - (RingWidth + RingGap) * (2 * rings.size)
                    Box(Modifier.width(inner), contentAlignment = Alignment.Center) { center() }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.m, Alignment.CenterHorizontally)) {
                    rings.forEach { Legend(it) }
                }
            }
        }
    }
}

@Composable
private fun Rings(
    rings: List<GaugeRing>,
    progress: Float,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.size(GaugeSize)) {
        val width = RingWidth.toPx()
        rings.forEachIndexed { index, ring ->
            val fraction = ring.fraction.drawable() ?: return@forEachIndexed
            val inset = width / 2 + index * (width + RingGap.toPx())
            val side = size.minDimension - 2 * inset
            val topLeft = Offset(inset, inset)
            val arcSize = Size(side, side)
            drawArc(track, TOP, FULL, useCenter = false, topLeft, arcSize, style = Stroke(width))
            val cap = (width / 2 / (side / 2) * (180 / PI)).toFloat()
            arcOf(fraction.coerceAtMost(1f) * progress, cap)?.let {
                val strokeCap = if (it.round) StrokeCap.Round else StrokeCap.Butt
                drawArc(ring.color, it.start, it.sweep, useCenter = false, topLeft, arcSize, style = Stroke(width, cap = strokeCap))
            }
        }
    }
}

@Composable
private fun Legend(ring: GaugeRing) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(ring.color))
        Text("${ring.label} ${ring.valueText}", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun GaugeRows(
    rings: List<GaugeRing>,
    progress: Float,
    center: @Composable () -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { center() }
        rings.forEach { ring ->
            ChartRow(ring.label, ring.valueText, ring.fraction.drawable(), ring.color, progress)
        }
    }
}

/** Rows fill their parent; where it sets no width, such as in a horizontal scroll, they take the gauge's. */
internal fun Modifier.rowsWidth(bounded: Boolean): Modifier = if (bounded) fillMaxWidth() else width(GaugeSize)

/** A label, its value and a bar of [fraction]; no bar when there is no number. */
@Composable
internal fun ChartRow(
    label: String,
    valueText: String,
    fraction: Float?,
    color: Color,
    progress: Float,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valueText, style = DsTokens.numbers.medium)
        fraction?.let {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val track = MaterialTheme.colorScheme.surfaceContainerHighest
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(track),
            ) {
                val part = it.coerceAtMost(1f)
                if (part > 0f) {
                    // A value above zero stays visible.
                    val length = maxOf(size.width * part * progress, SmallestPart.toPx())
                    drawRect(color, Offset(if (rtl) size.width - length else 0f, 0f), Size(length, size.height))
                }
            }
        }
    }
}
