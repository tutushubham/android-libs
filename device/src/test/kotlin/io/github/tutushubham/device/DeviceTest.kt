package io.github.tutushubham.device

import android.app.Application
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeviceTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val now = Instant.EPOCH

    private fun battery(cycles: Int?) =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 40)
            putExtra(BatteryManager.EXTRA_SCALE, 50)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_TEMPERATURE, 315)
            putExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            if (cycles != null) putExtra(BatteryManager.EXTRA_CYCLE_COUNT, cycles)
        }

    @Test
    fun readsWhatThePhoneReports() {
        val status = parseBattery(battery(cycles = 120), chargeCounter = 3_000_000, powerSaveOn = true, now = now)
        assertEquals(80, status.levelPercent?.value)
        assertEquals(ChargingState.Charging, status.charging)
        assertEquals(31.5f, status.temperatureCelsius?.value)
        assertEquals(BatteryHealth.Good, status.health)
        assertEquals(3_000_000L, status.chargeCounterMicroAmpHours?.value)
        assertTrue(status.powerSaveOn)
    }

    @Test
    fun aZeroTemperatureIsNotShownButAFrostIs() {
        fun at(tenths: Int) = parseBattery(battery(null).putExtra(BatteryManager.EXTRA_TEMPERATURE, tenths), 1, false, now)

        assertNull(at(0).temperatureCelsius)
        assertEquals(-5f, at(-50).temperatureCelsius?.value)
    }

    @Test
    fun cycleCountIsShownOnlyWhenReported() {
        assertEquals(120, parseBattery(battery(120), 1, false, now).cycleCount?.value)
        assertNull(parseBattery(battery(0), 1, false, now).cycleCount)
        assertNull(parseBattery(battery(null), 1, false, now).cycleCount)
    }

    @Test
    @Config(sdk = [33])
    fun noCycleCountBeforeAndroid14() {
        assertNull(parseBattery(battery(120), 1, false, now).cycleCount)
    }

    @Test
    fun missingValuesStayNull() {
        val status = parseBattery(Intent(), chargeCounter = Long.MIN_VALUE, powerSaveOn = false, now = now)
        assertNull(status.levelPercent)
        assertNull(status.charging)
        assertNull(status.temperatureCelsius)
        assertNull(status.voltageMillivolts)
        assertNull(status.health)
        assertNull(status.technology)
        assertNull(status.chargeCounterMicroAmpHours)
    }

    @Test
    fun theReaderEmitsTheStickyValue() {
        @Suppress("DEPRECATION")
        app.sendStickyBroadcast(battery(null))
        val status = runBlocking { BatteryReader(app).battery().first() }
        assertEquals(80, status.levelPercent?.value)
    }

    @Test
    fun aPlugChangeAloneIsSentAgain() =
        runBlocking {
            fun plugged(source: Int) = battery(null).putExtra(BatteryManager.EXTRA_PLUGGED, source)

            @Suppress("DEPRECATION")
            app.sendStickyBroadcast(plugged(BatteryManager.BATTERY_PLUGGED_AC))
            var sent = 0
            val job = launch(start = CoroutineStart.UNDISPATCHED) { BatteryReader(app).battery().collect { sent++ } }

            suspend fun settle() {
                shadowOf(Looper.getMainLooper()).idle()
                repeat(10) { yield() }
            }
            settle()
            assertEquals(1, sent)

            app.sendBroadcast(plugged(BatteryManager.BATTERY_PLUGGED_AC))
            settle()
            assertEquals(1, sent)

            app.sendBroadcast(plugged(BatteryManager.BATTERY_PLUGGED_USB))
            settle()
            assertEquals(2, sent)
            job.cancel()
        }

    @Test
    fun anUnavailableScreenReturnsFalseInsteadOfCrashing() {
        shadowOf(app).checkActivities(true)
        assertFalse(SystemScreens(app).open(SystemScreen.BatterySaver))
    }

    @Test
    fun anAvailableScreenIsStarted() {
        assertTrue(SystemScreens(app).open(SystemScreen.Display))
        assertEquals("android.settings.DISPLAY_SETTINGS", shadowOf(app).nextStartedActivity.action)
    }
}
