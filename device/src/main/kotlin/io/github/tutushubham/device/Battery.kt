package io.github.tutushubham.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

public enum class ChargingState { Charging, Discharging, Full, NotCharging }

public enum class BatteryHealth { Good, Overheat, Dead, OverVoltage, Cold, Failure }

/** What the phone reports about its battery. A null means the phone does not report it; nothing is guessed. */
public data class BatteryStatus(
    public val levelPercent: Measurement<Int>?,
    public val charging: ChargingState?,
    public val temperatureCelsius: Measurement<Float>?,
    public val voltageMillivolts: Measurement<Int>?,
    public val health: BatteryHealth?,
    public val technology: String?,
    public val chargeCounterMicroAmpHours: Measurement<Long>?,
    public val cycleCount: Measurement<Int>?,
    public val powerSaveOn: Boolean,
)

public interface BatteryReader {
    /**
     * The current status, then every change while collected. A change of power source (mains, USB, wireless)
     * also sends the status, although [BatteryStatus] does not carry it.
     */
    public fun battery(): Flow<BatteryStatus>
}

/** The [BatteryReader] of this phone. Needs no permission. */
public fun BatteryReader(context: Context): BatteryReader = AndroidBatteryReader(context.applicationContext)

private class AndroidBatteryReader(
    private val context: Context,
) : BatteryReader {
    override fun battery(): Flow<BatteryStatus> =
        callbackFlow {
            val manager = context.getSystemService(BatteryManager::class.java)
            val power = context.getSystemService(PowerManager::class.java)
            // Read on the collector's thread and written on the main thread.
            val last = AtomicReference<Intent?>(null)

            fun send() {
                val intent = last.get() ?: return
                val counter = manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                val status = parseBattery(intent, counter, power.isPowerSaveMode, Instant.now())
                trySend(status to intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
            }
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(
                        context: Context,
                        intent: Intent,
                    ) {
                        if (intent.action == Intent.ACTION_BATTERY_CHANGED) last.set(intent)
                        send()
                    }
                }
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            // Both are system broadcasts. The battery one is sticky, so registering returns the current value.
            val sticky =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    context.registerReceiver(receiver, filter)
                }
            if (sticky != null) {
                // A broadcast that already arrived is newer than the sticky value.
                last.compareAndSet(null, sticky)
                send()
            }
            awaitClose { context.unregisterReceiver(receiver) }
        }.conflate()
            .distinctUntilChanged { old, new -> old.first.readings() == new.first.readings() && old.second == new.second }
            .map { it.first }
}

// Everything but the timestamps, so an unchanged reading is not sent twice.
private fun BatteryStatus.readings(): List<Any?> =
    listOf(
        levelPercent?.value,
        charging,
        temperatureCelsius?.value,
        voltageMillivolts?.value,
        health,
        technology,
        chargeCounterMicroAmpHours?.value,
        cycleCount?.value,
        powerSaveOn,
    )

internal fun parseBattery(
    intent: Intent,
    chargeCounter: Long,
    powerSaveOn: Boolean,
    now: Instant,
): BatteryStatus {
    fun <T : Any> reported(value: T) = Measurement(value, Source.Reported, now)

    fun extra(name: String): Int? = if (intent.hasExtra(name)) intent.getIntExtra(name, 0) else null

    val level = extra(BatteryManager.EXTRA_LEVEL)
    val scale = extra(BatteryManager.EXTRA_SCALE)
    val cycles =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) extra(BatteryManager.EXTRA_CYCLE_COUNT) else null
    return BatteryStatus(
        levelPercent = if (level != null && level >= 0 && scale != null && scale > 0) reported(level * 100 / scale) else null,
        charging =
            when (extra(BatteryManager.EXTRA_STATUS)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> ChargingState.Charging
                BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingState.Discharging
                BatteryManager.BATTERY_STATUS_FULL -> ChargingState.Full
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingState.NotCharging
                else -> null
            },
        // Reported in tenths of a degree. A phone with no sensor may report 0, so 0 is not shown.
        temperatureCelsius = extra(BatteryManager.EXTRA_TEMPERATURE)?.takeIf { it != 0 }?.let { reported(it / 10f) },
        voltageMillivolts = extra(BatteryManager.EXTRA_VOLTAGE)?.takeIf { it > 0 }?.let { reported(it) },
        health =
            when (extra(BatteryManager.EXTRA_HEALTH)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.Good
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.Overheat
                BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.Dead
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OverVoltage
                BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.Cold
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.Failure
                else -> null
            },
        technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() },
        // Unsupported counters come back as Long.MIN_VALUE or 0.
        chargeCounterMicroAmpHours = chargeCounter.takeIf { it > 0 }?.let { reported(it) },
        // Some phones report 0 for "unknown", so 0 is not shown as a count.
        cycleCount = cycles?.takeIf { it > 0 }?.let { reported(it) },
        powerSaveOn = powerSaveOn,
    )
}
