package io.github.tutushubham.widgetkit

import androidx.compose.runtime.Composable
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

/** What fits: the layout, how many buttons keep their size, and how many text lines are left room for. */
internal data class Fit(
    val layout: WidgetLayout,
    val buttons: Int,
    val lines: Int,
)

internal fun fit(
    size: DpSize,
    fontScale: Float,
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
            Fit(layout, (width / Target).toInt(), (spare / (LineHeight * fontScale)).toInt())
        }
    }
}

/**
 * A status and a few buttons. It takes text and [WidgetAction]s and has no content slot, so nothing else, an ad
 * included, can be placed on it. Use `SizeMode.Exact` so the layout follows the widget's size.
 *
 * Pass [actions] through [widgetActions]. Buttons that do not fit at full size are left out from the end, and text lines
 * give way to the buttons. The compact layout shows only [compactAction].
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
    val room = fit(size, LocalContext.current.resources.configuration.fontScale)
    val shown = actions.take(room.buttons)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(horizontal = Padding, vertical = if (size.height < Target + Padding * 2) 0.dp else Padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (room.layout) {
            WidgetLayout.Compact -> {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(title, style = heading, maxLines = 1)
                        lines.firstOrNull()?.let { Text(it, style = body, maxLines = 1) }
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
                Text(title, style = heading, maxLines = 1)
                lines.take(room.lines).forEach { Text(it, style = body, maxLines = 1) }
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
