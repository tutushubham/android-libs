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

/**
 * A status and a few buttons. It takes text and [WidgetAction]s and has no content slot, so nothing else, an ad
 * included, can be placed on it. Use `SizeMode.Exact` so the layout follows the widget's size.
 *
 * Pass [actions] through [widgetActions]. The compact layout shows only [compactAction].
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
    val layout = widgetLayout(LocalSize.current)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (layout) {
            WidgetLayout.Compact -> {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(title, style = heading, maxLines = 1)
                        lines.firstOrNull()?.let { Text(it, style = body, maxLines = 1) }
                    }
                    compactAction?.let { ActionButton(it, labelled = false) }
                }
            }

            WidgetLayout.Wide -> {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = heading, maxLines = 1, modifier = GlanceModifier.defaultWeight())
                    actions.forEach { ActionButton(it, labelled = false) }
                }
            }

            WidgetLayout.Full -> {
                Text(title, style = heading, maxLines = 1)
                lines.forEach { Text(it, style = body, maxLines = 1) }
                if (actions.isNotEmpty()) {
                    Row(GlanceModifier.fillMaxWidth().padding(top = 8.dp)) {
                        actions.forEach { ActionButton(it, labelled = true, GlanceModifier.defaultWeight()) }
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
