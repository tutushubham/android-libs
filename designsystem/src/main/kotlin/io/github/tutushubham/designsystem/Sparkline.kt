package io.github.tutushubham.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Unbroken runs of readings as points in a 0 to 1 box, oldest at x 0 and the largest value at y 0. A missing
 * reading (null or not finite) ends a run: nothing is drawn across it. Equal readings sit in the middle.
 */
internal fun sparkRuns(values: List<Float?>): List<List<Offset>> {
    val present = values.mapNotNull { it?.takeIf(Float::isFinite) }
    if (present.isEmpty()) return emptyList()
    val low = present.min()
    val span = present.max() - low
    val runs = mutableListOf<List<Offset>>()
    var run = mutableListOf<Offset>()
    values.forEachIndexed { i, value ->
        if (value == null || !value.isFinite()) {
            if (run.isNotEmpty()) runs += run
            run = mutableListOf()
        } else {
            val x = if (values.size == 1) 0.5f else i / (values.size - 1f)
            run += Offset(x, if (span == 0f) 0.5f else 1f - (value - low) / span)
        }
    }
    if (run.isNotEmpty()) runs += run
    return runs
}

private const val AREA_ALPHA = 0.2f

/** The width where the parent sets none, such as in a horizontal scroll. */
private val UnboundedWidth = 96.dp

/** The parent's width, or [UnboundedWidth] where it sets none. A canvas has no width of its own. */
private fun Modifier.widthOrDefault(): Modifier =
    layout { measurable, constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(constraints.minWidth, UnboundedWidth.roundToPx())
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/**
 * A line of readings in the order taken, with a soft area under it. It has no words of its own, so
 * [contentDescription] says what it shows and its values. Time runs from the start side. The height is scaled
 * from the lowest reading to the highest, not from zero, so it shows change and not size.
 */
@Composable
public fun Sparkline(
    values: List<Float?>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val progress = arrivalProgress()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.widthOrDefault().height(48.dp).clearAndSetSemantics { this.contentDescription = contentDescription }) {
        val stroke = 2.dp.toPx()
        // Inset by the radius of a single reading's dot, so it is whole at the edges.
        val width = size.width - 2 * stroke
        val height = size.height - 2 * stroke

        fun place(point: Offset): Offset {
            val x = stroke + point.x * width
            return Offset(if (rtl) size.width - x else x, stroke + point.y * height)
        }
        val shown = size.width * progress
        clipRect(left = if (rtl) size.width - shown else 0f, right = if (rtl) size.width else shown) {
            sparkRuns(values).forEach { run ->
                val points = run.map(::place)
                if (points.size == 1) {
                    drawCircle(color, radius = stroke, center = points.single())
                } else {
                    val line = Path().apply { moveTo(points.first().x, points.first().y) }
                    points.drop(1).forEach { line.lineTo(it.x, it.y) }
                    val area =
                        Path().apply {
                            addPath(line)
                            lineTo(points.last().x, size.height)
                            lineTo(points.first().x, size.height)
                            close()
                        }
                    drawPath(area, color.copy(alpha = AREA_ALPHA))
                    drawPath(line, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
