package io.github.tutushubham.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/**
 * The visual frame for an ad: a 1dp outline, the word from [label] top-start, and the [content] below it.
 * [content] is laid out in a [Column], so it may emit no node (no fill) or several, stacked vertically. With no content, or content that
 * measures zero height, the whole slot has zero size: no empty frame and no
 * lone label. The library knows no ad type; the ads library fills the slot.
 */
@Composable
public fun AdSlotFrame(
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.ds_ad_label),
    content: (@Composable () -> Unit)? = null,
) {
    if (content == null) return
    val padding = with(androidx.compose.ui.platform.LocalDensity.current) { DsTokens.spacing.s.roundToPx() }
    val description = stringResource(R.string.ds_ad_description)
    val shape = MaterialTheme.shapes.medium
    Layout(
        content = {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column { content() }
        },
        modifier =
            modifier
                .semantics { contentDescription = description }
                .clip(shape)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape),
    ) { measurables, constraints ->
        val inner = constraints.copy(minWidth = 0, minHeight = 0, maxWidth = (constraints.maxWidth - 2 * padding).coerceAtLeast(0))
        val labelPlaceable = measurables[0].measure(inner)
        val contentPlaceable = measurables[1].measure(inner.copy(maxHeight = Constraints.Infinity))
        if (contentPlaceable.height == 0) {
            layout(0, 0) {}
        } else {
            val width = constraints.maxWidth.takeIf { it != Constraints.Infinity } ?: (contentPlaceable.width + 2 * padding)
            val height = padding + labelPlaceable.height + contentPlaceable.height + padding
            layout(width, height) {
                labelPlaceable.placeRelative(padding, padding)
                contentPlaceable.placeRelative(padding, padding + labelPlaceable.height)
            }
        }
    }
}
