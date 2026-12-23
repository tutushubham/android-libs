package io.github.tutushubham.catalog

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.access.writeSettingsAccess
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.model.AccessId

/** Live state of the `access` providers. Grant one in system settings and come back. */
@Composable
fun AccessScreen(providersFor: (Context) -> List<AccessProvider> = { listOf(writeSettingsAccess(it), usageAccess(it)) }) {
    val context = LocalContext.current
    val manager = remember(context) { AccessManager(providersFor(context)) }
    var notOpened by remember { mutableStateOf<AccessId?>(null) }
    LifecycleResumeEffect(manager) {
        manager.refresh()
        onPauseOrDispose { }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        manager.providers.forEach { provider ->
            val state by provider.state.collectAsState()
            Text("${provider.id.value}: ${state.name}")
            OutlinedButton(onClick = { notOpened = if (provider.request()) null else provider.id }) { Text("Open ${provider.id.value}") }
            if (notOpened == provider.id) {
                Text("${provider.id.value} is not available on this phone.", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}
