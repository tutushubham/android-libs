package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.haptics.Haptics
import io.github.tutushubham.haptics.Sound
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import kotlinx.coroutines.launch

/** The stored settings, and each haptic and the completion sound as they respect them. */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val settings by remember(repository) { repository.settings }.collectAsState(initial = Settings())
    val current by rememberUpdatedState(settings)
    val view = LocalView.current
    val haptics = remember(view) { Haptics(view) { current } }
    val sound = remember(view) { Sound(view) { current } }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        Toggle("Haptic feedback", settings.haptics) { scope.launch { repository.setHaptics(it) } }
        Toggle("Sound", settings.sound) { scope.launch { repository.setSound(it) } }
        HapticEvent.entries.forEach { event ->
            OutlinedButton(onClick = { haptics.perform(event) }) { Text(event.name) }
        }
        OutlinedButton(onClick = { sound.completion() }) { Text("Completion sound") }
    }
}

@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = null)
    }
}
