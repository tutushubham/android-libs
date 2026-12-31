package io.github.tutushubham.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val CellWidth = 200.dp
private val SmallestWidth = 160.dp
private val CellHeight = 260.dp
private val CellShape = RoundedCornerShape(40.dp)
private val TerminalShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
private val SurfaceLine = 2.dp
private val Ripple = 6.dp
private const val RIPPLE_MILLIS = 2000
private const val WAVE_STEPS = 48

/** Whether the surface is moving, for tests: a repeating animation cannot be watched from one. */
internal val FillRippling = SemanticsPropertyKey<Boolean>("FillRippling")

/** The part of the cell that is filled, or null for no number. */
internal fun fillOf(level: Float?): Float? = level.drawable()?.coerceAtMost(1f)

/**
 * The height of the wave above and below the mean: at most [most], and never past the floor or the top, so the
 * mean stays the level. A full or empty cell is flat.
 */
internal fun rippleAmplitude(
    filled: Float,
    height: Float,
    most: Float,
): Float = minOf(most, filled, height - filled).coerceAtLeast(0f)

/**
 * A cell filled to [level], 0 to 1 of a reported or measured number: the liquid's mean height is that part of
 * the cell. A null level (or one that is not a number) fills nothing, and [content] then says so. The surface
 * ripples only while [live], and not at all when animations are off. [terminal] draws the cap of a battery.
 *
 * [content] sits centred over the cell and holds all its words; the whole is one screen reader stop. The cell
 * grows with it and with the font scale. [color] must keep the theme's `onSurface` text readable.
 */
@Composable
public fun FillCell(
    level: Float?,
    live: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primaryContainer,
    surfaceColor: Color = MaterialTheme.colorScheme.primary,
    terminal: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fill = fillOf(level)
    val progress = arrivalProgress()
    val rippling = live && !DsTokens.reducedMotion && fill != null && fill > 0f && fill < 1f
    val phase = if (rippling) ripplePhase() else null
    val widest = CellWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val empty = MaterialTheme.colorScheme.surfaceContainerLow
    val outline = MaterialTheme.colorScheme.outline
    Column(
        modifier =
            modifier
                .widthIn(min = SmallestWidth, max = widest)
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { set(FillRippling, rippling) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (terminal) {
            Box(
                Modifier
                    .width(48.dp)
                    .height(12.dp)
                    .clip(TerminalShape)
                    .background(outline),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = CellHeight)
                    .clip(CellShape)
                    .background(empty)
                    .drawBehind { fill?.let { liquid(it * progress, phase, color, surfaceColor) } }
                    .border(2.dp, outline, CellShape),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                ProvideTextStyle(LocalTextStyle.current.ownDirection()) {
                    Column(
                        modifier = Modifier.padding(DsTokens.spacing.m),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun ripplePhase(): State<Float> =
    rememberInfiniteTransition(label = "ripple").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(RIPPLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

/** Fills from the floor to [part] of the height; a value above zero stays visible. */
private fun DrawScope.liquid(
    part: Float,
    phase: State<Float>?,
    color: Color,
    surfaceColor: Color,
) {
    if (part <= 0f) return
    val filled = maxOf(size.height * part, SurfaceLine.toPx())
    val mean = size.height - filled
    val amplitude = if (phase == null) 0f else rippleAmplitude(filled, size.height, Ripple.toPx())
    val shift = phase?.value ?: 0f
    val surface = Path()
    for (step in 0..WAVE_STEPS) {
        val along = step / WAVE_STEPS.toFloat()
        // One whole wave across, so what is above the mean is what is below it.
        val y = mean + amplitude * sin(2 * PI * (along + shift)).toFloat()
        if (step == 0) surface.moveTo(0f, y) else surface.lineTo(size.width * along, y)
    }
    val body =
        Path().apply {
            addPath(surface)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
    drawPath(body, color)
    drawPath(surface, surfaceColor, style = Stroke(SurfaceLine.toPx()))
}
