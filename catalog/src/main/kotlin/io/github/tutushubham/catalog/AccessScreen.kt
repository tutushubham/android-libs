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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.access.writeSettingsAccess
import io.github.tutushubham.designsystem.DsTokens

/** Live state of the `access` providers. Grant one in system settings and come back. */
@Composable
fun AccessScreen() {
    val context = LocalContext.current
    val manager = remember(context) { AccessManager(listOf(writeSettingsAccess(context), usageAccess(context))) }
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
            OutlinedButton(onClick = { provider.request() }) { Text("Open ${provider.id.value}") }
        }
    }
}
