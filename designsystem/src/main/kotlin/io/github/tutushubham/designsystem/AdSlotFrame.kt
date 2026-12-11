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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/**
 * The visual frame for an ad: a 1dp outline, the word from [label] top-start, and the [content] below it.
 * [content] is laid out in a [Column], so it may emit no node (no fill) or several, stacked vertically. With no content, or content that
 * measures zero height, the whole slot has zero size: no empty frame and no
 * lone label. The library knows no ad type; the ads library fills the slot.
 *
 * A shown slot keeps `spacing.l` (24dp) clear above and below the frame (ux-flows AS3); horizontal gutters come from the pane.
 * An empty slot is still a layout child: inside `Arrangement.spacedBy` the parent's gaps around it remain, so place it without one.
 * The slot is one focus target (AS9): it reads "Advertisement" (not the visible [label]) and then the content text; clickable content
 * stays its own target. [modifier] wraps the clearance too, so a background, border or tag set there covers it. A container shorter
 * than the clearance leaves no room and the slot collapses to zero size.
 */
@Composable
public fun AdSlotFrame(
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.ds_ad_label),
    content: (@Composable () -> Unit)? = null,
) {
    if (content == null) return
    val density = LocalDensity.current
    val padding = with(density) { DsTokens.spacing.s.roundToPx() }
    val clearance = with(density) { DsTokens.spacing.l.roundToPx() }
    val description = stringResource(R.string.ds_ad_description)
    val shape = MaterialTheme.shapes.medium
    Layout(
        content = {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Spoken as the first text of the merged slot (AS1): a contentDescription on the slot would replace the ad's own text.
                modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(description) },
            )
            Column { content() }
        },
        modifier =
            modifier
                .layout { measurable, constraints ->
                    val frame = measurable.measure(constraints.offset(vertical = -2 * clearance).copy(minHeight = 0))
                    if (frame.height == 0) {
                        layout(0, 0) { frame.placeRelative(0, 0) }
                    } else {
                        layout(frame.width, frame.height + 2 * clearance) { frame.placeRelative(0, clearance) }
                    }
                }.semantics(mergeDescendants = true) {}
                .clip(shape)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape),
    ) { measurables, constraints ->
        val maxWidth = if (constraints.hasBoundedWidth) (constraints.maxWidth - 2 * padding).coerceAtLeast(0) else Constraints.Infinity
        val inner = constraints.copy(minWidth = 0, minHeight = 0, maxWidth = maxWidth)
        val labelPlaceable = measurables[0].measure(inner)
        val contentPlaceable = measurables[1].measure(inner.copy(maxHeight = Constraints.Infinity))
        if (contentPlaceable.height == 0) {
            layout(0, 0) {}
        } else {
            val width =
                if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    maxOf(labelPlaceable.width, contentPlaceable.width) + 2 * padding
                }
            val height = padding + labelPlaceable.height + contentPlaceable.height + padding
            layout(width, height) {
                labelPlaceable.placeRelative(padding, padding)
                contentPlaceable.placeRelative(padding, padding + labelPlaceable.height)
            }
        }
    }
}
