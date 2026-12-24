package io.github.tutushubham.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/** One bar of a [BarChart]: [value] is a measured number from zero up, or null for none; [valueText] says it. */
@Immutable
public data class Bar(
    val label: String,
    val value: Float?,
    val valueText: String,
)

private val PlotHeight = 96.dp
private val SmallestBar = 2.dp
private val SmallestSlot = 40.dp

/**
 * Bars from a zero baseline in the order given, from the start side, each with its label. It is one screen
 * reader stop that reads every label and value. At large text, or where the bars do not fit, it shows rows.
 * It measures its own width, so it cannot be asked for intrinsic sizes (`IntrinsicSize`).
 */
@Composable
public fun BarChart(
    bars: List<Bar>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val progress = arrivalProgress()
    val top = bars.mapNotNull { it.value.drawable() }.maxOrNull() ?: 0f
    val largeText = LocalDensity.current.fontScale > ROWS_FONT_SCALE
    val spoken = bars.joinToString(". ") { "${it.label}: ${it.valueText}" }

    fun fraction(bar: Bar): Float? = bar.value.drawable()?.let { if (top == 0f) 0f else it / top }
    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
        val gap = DsTokens.spacing.xs
        // The least width that gives every bar its slot; used as the width where the parent sets none.
        val needed = max(SmallestSlot * bars.size + gap * (bars.size - 1), 0.dp)
        val bounded = constraints.hasBoundedWidth
        if (largeText || (bounded && maxWidth < needed)) {
            Column(Modifier.rowsWidth(bounded), verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m)) {
                bars.forEach { ChartRow(it.label, it.valueText, fraction(it), color, progress) }
            }
        } else {
            val width = if (bounded) Modifier.fillMaxWidth() else Modifier.width(needed)
            Row(width, horizontalArrangement = Arrangement.spacedBy(gap)) {
                bars.forEach { bar ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth(0.6f).height(PlotHeight), contentAlignment = Alignment.BottomCenter) {
                            val part = fraction(bar) ?: 0f
                            if (part > 0f) {
                                val height = max(PlotHeight * part * progress, SmallestBar)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(height)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(color),
                                )
                            }
                        }
                        Text(bar.label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
