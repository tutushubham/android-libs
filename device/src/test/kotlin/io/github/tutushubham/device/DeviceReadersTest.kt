package io.github.tutushubham.device

import android.app.ActivityManager
import android.app.Application
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// 32 is the oldest runtime at hand (minSdk is 31) and takes the pre-33 register branch.
@Config(sdk = [32, 35, 36])
class DeviceReadersTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    private fun battery(level: Int) =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
        }

    private fun batteryReceivers() = shadowOf(app).registeredReceivers.count { it.intentFilter.hasAction(Intent.ACTION_BATTERY_CHANGED) }

    @Test
    fun theReaderEmitsChangesAndUnregistersWhenCancelled() =
        runBlocking {
            @Suppress("DEPRECATION")
            app.sendStickyBroadcast(battery(80))
            val seen = mutableListOf<BatteryStatus>()
            val job = launch(Dispatchers.Unconfined) { BatteryReader(app).battery().collect { seen += it } }

            suspend fun settle() {
                repeat(5) {
                    shadowOf(Looper.getMainLooper()).idle()
                    yield()
                }
            }
            settle()
            assertEquals(1, batteryReceivers())

            app.sendBroadcast(battery(20))
            settle()
            assertEquals(20, seen.last().levelPercent?.value)

            shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(true)
            app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
            settle()
            assertTrue(seen.last().powerSaveOn)
            assertEquals(20, seen.last().levelPercent?.value)

            job.cancelAndJoin()
            assertEquals(0, batteryReceivers())
        }

    @Test
    fun memoryIsWhatActivityManagerReports() {
        val info =
            ActivityManager.MemoryInfo().apply {
                totalMem = 8_000
                availMem = 3_000
                lowMemory = true
            }
        shadowOf(app.getSystemService(ActivityManager::class.java)).setMemoryInfo(info)

        val status = MemoryReader(app).read()
        assertEquals(8_000L, status.totalBytes.value)
        assertEquals(3_000L, status.availableBytes.value)
        assertTrue(status.low)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun displayIsTheDefaultDisplaysMode() {
        val mode = app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).mode

        val status = DisplayInfoReader(app).read()!!
        assertEquals(1080, status.widthPixels)
        assertEquals(2400, status.heightPixels)
        assertEquals(480, status.densityDpi)
        assertEquals(mode.refreshRate, status.refreshRateHz)
    }
}
