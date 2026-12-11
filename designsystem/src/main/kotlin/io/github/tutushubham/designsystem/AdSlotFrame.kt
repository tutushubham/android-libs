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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/**
 * The visual frame for an ad: a 1dp outline, the word from [label] top-start, and the [content] below it.
 * [content] is laid out in a [Column], so it may emit no node (no fill) or several, stacked vertically. With no content, or content that
 * measures zero height, the whole slot has zero size: no empty frame, no lone label and no spacing.
 *
 * When it shows an ad, the slot draws its own 24dp (`space.l`) clearance above the frame (ux-flows AS3), so put it last in the
 * content and outside any `Arrangement.spacedBy`, which would add a gap even when the slot is empty. Gutters and the fold come
 * from the pane: the slot takes the width it is given (AS4). The frame is one accessibility focus target, read as
 * "Advertisement" before its label and text (AS1, AS9); a clickable creative or an ad view hosted in `AndroidView` stays its own
 * focus stop inside it. The library knows no ad type; the ads library fills the slot.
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
            Layout(
                content = {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column { content() }
                },
                modifier =
                    Modifier
                        .semantics(mergeDescendants = true) { contentDescription = description }
                        .clip(shape)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape),
            ) { measurables, constraints ->
                // Under unbounded width (a LazyRow, a horizontal scroll) the content keeps its own width.
                val innerMaxWidth =
                    if (constraints.hasBoundedWidth) (constraints.maxWidth - 2 * padding).coerceAtLeast(0) else Constraints.Infinity
                val inner = Constraints(maxWidth = innerMaxWidth)
                val labelPlaceable = measurables[0].measure(inner)
                val contentPlaceable = measurables[1].measure(inner)
                if (contentPlaceable.height == 0) {
                    layout(0, 0) {}
                } else {
                    val width =
                        if (constraints.hasBoundedWidth) {
                            constraints.maxWidth
                        } else {
                            (maxOf(labelPlaceable.width, contentPlaceable.width) + 2 * padding).coerceAtLeast(constraints.minWidth)
                        }
                    val height = padding + labelPlaceable.height + contentPlaceable.height + padding
                    layout(width, height) {
                        labelPlaceable.placeRelative(padding, padding)
                        contentPlaceable.placeRelative(padding, padding + labelPlaceable.height)
                    }
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val frame = measurables[0].measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        if (frame.height == 0) {
            layout(0, 0) {}
        } else {
            layout(frame.width, frame.height + clearance) { frame.placeRelative(0, clearance) }
        }
    }
}
