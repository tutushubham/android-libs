package io.github.tutushubham.catalog

import android.Manifest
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester

/** The `disclosure` flow for a runtime permission and a special access. The words are the catalog's, as an app's would be. */
@Composable
fun DisclosureScreen() {
    val context = LocalContext.current
    val usage = remember(context) { usageAccess(context) }
    var last by rememberSaveable { mutableStateOf("none") }
    val notifications =
        rememberDisclosureRequester(
            DisclosureTarget.Runtime(listOf(Manifest.permission.POST_NOTIFICATIONS)),
            DisclosureText(
                title = "Allow notifications?",
                body = "The catalog posts no notifications; this only shows the request flow.",
                acceptLabel = "Continue",
                declineLabel = "Not now",
                settingsNote = "Notifications are turned off for this app, so Android will not ask again.",
                settingsLabel = "Open App Info",
            ),
        ) { last = it.name }
    val usageRequester =
        rememberDisclosureRequester(
            DisclosureTarget.Special(usage),
            DisclosureText(
                title = "Allow usage access?",
                body = "Usage access shows which apps ran recently. It stays on this phone.",
                acceptLabel = "Open settings",
                declineLabel = "Not now",
                settingsNote = "",
                settingsLabel = "",
            ),
        ) { last = it.name }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        OutlinedButton(onClick = notifications::launch) { Text("Ask for notifications") }
        OutlinedButton(onClick = usageRequester::launch) { Text("Ask for usage access") }
        Text("Last result: $last")
    }
}
