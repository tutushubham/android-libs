package io.github.tutushubham.widgetkit

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

/** The three shapes of a status widget. */
public enum class WidgetLayout {
    /** Narrow (2x1): title, first line and one button. */
    Compact,

    /** Wide and short (4x1): title and buttons without labels. */
    Wide,

    /** Wide and tall (4x2): title, lines and labelled buttons. */
    Full,
}

public fun widgetLayout(size: DpSize): WidgetLayout =
    when {
        size.width < 220.dp -> WidgetLayout.Compact
        size.height < 130.dp -> WidgetLayout.Wide
        else -> WidgetLayout.Full
    }

private val Padding = 8.dp
private val Target = 48.dp
private val TitleWidth = 72.dp
private val ButtonRow = 64.dp

/** Height of one line of the title and of a text line at font scale 1. */
private val TitleHeight = 30.dp
private val LineHeight = 20.dp

/** The smaller heights a one-row compact widget uses to show both parts of its line. */
private val SmallTitleHeight = 24.dp
private val SmallLineHeight = 16.dp
private const val PART_SEPARATOR = " · "

/**
 * What fits: the layout, how many buttons keep their size, how many text lines are left room for, and whether those lines
 * go beside the title because there is no room for them under it.
 */
internal data class Fit(
    val layout: WidgetLayout,
    val buttons: Int,
    val lines: Int,
    val beside: Boolean = false,
)

internal fun fit(
    size: DpSize,
    fontScale: Float,
    wanted: Int = 2,
): Fit {
    var layout = widgetLayout(size)
    // Large text can leave no room for the labelled row under the title.
    if (layout == WidgetLayout.Full && size.height < Padding * 2 + TitleHeight * fontScale + ButtonRow) {
        layout = WidgetLayout.Wide
    }
    val width = size.width - Padding * 2
    val tallEnough = size.height >= Target
    return when (layout) {
        WidgetLayout.Compact -> {
            Fit(layout, if (tallEnough && width >= Target) 1 else 0, 1)
        }

        WidgetLayout.Wide -> {
            Fit(layout, if (tallEnough) ((width - TitleWidth) / Target).toInt() else 0, 0)
        }

        WidgetLayout.Full -> {
            val spare = size.height - Padding * 2 - TitleHeight * fontScale - ButtonRow
            val line = LineHeight * fontScale
            val under = (spare / line).toInt().coerceAtMost(wanted)
            val next = ((size.height - Padding * 2 - ButtonRow) / line).toInt().coerceAtMost(wanted)
            val beside = next > under
            Fit(layout, (width / Target).toInt(), if (beside) next else under, beside)
        }
    }
}

/** How the compact layout sets its text: the first line's parts, and whether the smaller text is needed. */
internal data class CompactText(
    val rows: List<String>,
    val small: Boolean,
    val height: Dp,
)

/**
 * A compact widget is too narrow for a line such as `Charging · 30.0 °C`, so its two parts get a row each, in smaller
 * text if the widget is one short row. Where even that does not fit, the line stays whole and is cut at the end.
 */
internal fun compactText(
    line: String?,
    height: Dp,
    fontScale: Float,
): CompactText {
    val parts = line?.split(PART_SEPARATOR).orEmpty()
    if (parts.size == 2) {
        val normal = (TitleHeight + LineHeight * 2) * fontScale
        if (normal <= height) return CompactText(parts, small = false, height = normal)
        val small = (SmallTitleHeight + SmallLineHeight * 2) * fontScale
        if (small <= height) return CompactText(parts, small = true, height = small)
    }
    val rows = listOfNotNull(line)
    return CompactText(rows, small = false, height = (TitleHeight + LineHeight * rows.size) * fontScale)
}

/**
 * A status and a few buttons. It takes text and [WidgetAction]s and has no content slot, so nothing else, an ad
 * included, can be placed on it. Use `SizeMode.Exact` so the layout follows the widget's size.
 *
 * Pass [actions] through [widgetActions]. Buttons that do not fit at full size are left out from the end, and text lines
 * move beside the title, then give way, to keep the buttons. The compact layout shows only [compactAction] and the first
 * line, with parts separated by ` · ` on rows of their own.
 */
@Composable
public fun StatusWidgetContent(
    title: String,
    actions: List<WidgetAction>,
    modifier: GlanceModifier = GlanceModifier,
    lines: List<String> = emptyList(),
    compactAction: WidgetAction? = actions.firstOrNull(),
) {
    val heading = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    val body = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 14.sp)
    val size = LocalSize.current
    val fontScale = LocalContext.current.resources.configuration.fontScale
    val room = fit(size, fontScale, lines.size)
    val shown = actions.take(room.buttons)
    val compact = compactText(lines.firstOrNull(), size.height, fontScale)
    val tight =
        size.height < Target + Padding * 2 ||
            (room.layout == WidgetLayout.Compact && size.height < compact.height + Padding * 2)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(horizontal = Padding, vertical = if (tight) 0.dp else Padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (room.layout) {
            WidgetLayout.Compact -> {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        val titleStyle = if (compact.small) TextStyle(heading.color, 18.sp, heading.fontWeight) else heading
                        val rowStyle = if (compact.small) TextStyle(body.color, 12.sp) else body
                        Text(title, style = titleStyle, maxLines = 1)
                        compact.rows.forEach { Text(it, style = rowStyle, maxLines = 1) }
                    }
                    compactAction?.takeIf { room.buttons > 0 }?.let { ActionButton(it, labelled = false) }
                }
            }

            WidgetLayout.Wide -> {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = heading, maxLines = 1, modifier = GlanceModifier.defaultWeight())
                    shown.forEach { ActionButton(it, labelled = false) }
                }
            }

            WidgetLayout.Full -> {
                if (room.beside) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = heading, maxLines = 1, modifier = GlanceModifier.padding(end = Padding))
                        Column { lines.take(room.lines).forEach { Text(it, style = body, maxLines = 1) } }
                    }
                } else {
                    Text(title, style = heading, maxLines = 1)
                    lines.take(room.lines).forEach { Text(it, style = body, maxLines = 1) }
                }
                if (shown.isNotEmpty()) {
                    Row(GlanceModifier.fillMaxWidth().padding(top = 8.dp)) {
                        shown.forEach { ActionButton(it, labelled = true, GlanceModifier.defaultWeight()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    action: WidgetAction,
    labelled: Boolean,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val spoken = context.getString(action.spokenLabel)
    Column(
        modifier =
            (if (labelled) modifier.height(56.dp) else modifier.size(48.dp))
                .semantics { contentDescription = spoken }
                .clickable(action.onClick(context)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(action.icon),
            contentDescription = null,
            modifier = GlanceModifier.size(24.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
        )
        if (labelled) {
            Text(
                context.getString(action.label),
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}
