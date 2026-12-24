package io.github.tutushubham.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        if (largeText || maxWidth < SmallestSlot * bars.size) {
            Column(verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m)) {
                bars.forEach { ChartRow(it.label, it.valueText, fraction(it), color, progress) }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs)) {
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
