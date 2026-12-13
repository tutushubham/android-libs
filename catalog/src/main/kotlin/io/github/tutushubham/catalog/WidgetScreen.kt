package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.glance.appwidget.GlanceAppWidgetManager
import io.github.tutushubham.designsystem.DsTokens
import kotlinx.coroutines.launch

/** Places the `widgetkit` sample widget on the home screen. */
@Composable
fun WidgetScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cannotPin by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        Text("A sample widget. Its button opens this screen.")
        OutlinedButton(
            onClick = {
                scope.launch {
                    cannotPin = !GlanceAppWidgetManager(context).requestPinGlanceAppWidget(CatalogWidgetReceiver::class.java)
                }
            },
        ) { Text("Add widget to home screen") }
        if (cannotPin) Text("This launcher cannot add it. Long-press the home screen and choose Widgets.")
    }
}
