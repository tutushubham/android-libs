package io.github.tutushubham.catalog

import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.widgetkit.DsWidgetTheme
import io.github.tutushubham.widgetkit.RefreshingWidgetReceiver
import io.github.tutushubham.widgetkit.StatusWidgetContent
import io.github.tutushubham.widgetkit.WidgetAction
import io.github.tutushubham.widgetkit.deepLinkAction
import io.github.tutushubham.widgetkit.widgetActions
import java.util.Date

private object OpenCatalog : WidgetAction {
    override val id = "open"
    override val label = R.string.widget_open
    override val spokenLabel = R.string.widget_open_spoken
    override val icon = R.drawable.ic_widget_open
    override val order = 0

    override fun onClick(context: Context) = deepLinkAction(context, Uri.parse("factory-catalog://open/widgetkit"))
}

class CatalogWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent {
            DsWidgetTheme(light = neutralColorScheme(false), dark = neutralColorScheme(true)) {
                StatusWidgetContent(
                    title = "widgetkit",
                    lines = listOf("Updated " + DateFormat.getTimeFormat(context).format(Date())),
                    actions = widgetActions(context, listOf(OpenCatalog)),
                )
            }
        }
    }
}

class CatalogWidgetReceiver : RefreshingWidgetReceiver() {
    override val glanceAppWidget = CatalogWidget()
}
