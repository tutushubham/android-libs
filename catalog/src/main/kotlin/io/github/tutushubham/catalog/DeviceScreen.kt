package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.DisplayInfoReader
import io.github.tutushubham.device.MemoryReader
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens

private const val NOT_REPORTED = "Not reported by this phone"

/** Live values from the `device` readers, and buttons for the system screens. */
@Composable
fun DeviceScreen() {
    val context = LocalContext.current
    val battery by remember(context) { BatteryReader(context).battery() }.collectAsStateWithLifecycle(initialValue = null)
    // Memory and display have no change events: read on resume and on "Read again".
    var reads by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        reads++
        onPauseOrDispose { }
    }
    val memory = remember(context, reads) { MemoryReader(context).read() }
    val display = remember(context, reads) { DisplayInfoReader(context).read() }
    val screens = remember(context) { SystemScreens(context) }
    var missing by remember { mutableStateOf<SystemScreen?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        Text("Battery", style = MaterialTheme.typography.titleMedium)
        battery?.let {
            Reading("Level", it.levelPercent?.value?.let { v -> "$v %" })
            Reading("Status", it.charging?.name)
            Reading("Temperature", it.temperatureCelsius?.value?.let { v -> "$v °C" })
            Reading("Voltage", it.voltageMillivolts?.value?.let { v -> "$v mV" })
            Reading("Health", it.health?.name)
            Reading("Technology", it.technology)
            Reading("Charge counter", it.chargeCounterMicroAmpHours?.value?.let { v -> "$v µAh" })
            Reading("Cycle count", it.cycleCount?.value?.toString())
            Reading("Battery saver", if (it.powerSaveOn) "On" else "Off")
        }
        Text("Memory", style = MaterialTheme.typography.titleMedium)
        Reading("Total", "${memory.totalBytes.value / 1_000_000} MB")
        Reading("Available", "${memory.availableBytes.value / 1_000_000} MB")
        Reading("Low memory", if (memory.low) "Yes" else "No")
        Text("Display", style = MaterialTheme.typography.titleMedium)
        Reading("Mode", display?.let { "${it.widthPixels} x ${it.heightPixels}, ${it.refreshRateHz} Hz, ${it.densityDpi} dpi" })
        OutlinedButton(onClick = { reads++ }) { Text("Read memory and display again") }
        Text("System screens", style = MaterialTheme.typography.titleMedium)
        SystemScreen.entries.forEach { screen ->
            OutlinedButton(onClick = { missing = if (screens.open(screen)) null else screen }) { Text(screen.name) }
        }
        missing?.let { Text("${it.name} is not available on this phone.") }
    }
}

@Composable
private fun Reading(
    name: String,
    value: String?,
) {
    Text("$name: ${value ?: NOT_REPORTED}")
}
