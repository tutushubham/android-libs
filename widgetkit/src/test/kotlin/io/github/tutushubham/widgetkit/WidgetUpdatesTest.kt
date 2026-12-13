package io.github.tutushubham.widgetkit

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class TestProvider : AppWidgetProvider()

class TestReceiver : RefreshingWidgetReceiver() {
    override val glanceAppWidget =
        object : GlanceAppWidget() {
            override suspend fun provideGlance(
                context: Context,
                id: GlanceId,
            ) = Unit
        }
}

@RunWith(RobolectricTestRunner::class)
class WidgetUpdatesTest {
    private val app = RuntimeEnvironment.getApplication()
    private val context: Context = app
    private val component = ComponentName(context, TestProvider::class.java)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    private fun scheduled(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(WidgetUpdates.workName(TestProvider::class.java)).get()

    private fun updateBroadcasts(): List<Intent> =
        shadowOf(app).broadcastIntents.filter { it.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE }

    @Test
    fun scheduleKeepsOneRefreshNoShorterThanTheSystemFloorAndCancelStopsIt() {
        WidgetUpdates.schedule(context, TestProvider::class.java, intervalMinutes = 60)
        WidgetUpdates.schedule(context, TestProvider::class.java, intervalMinutes = 1)

        assertEquals(15 * 60_000L, scheduled().single().periodicityInfo?.repeatIntervalMillis)

        WidgetUpdates.cancel(context, TestProvider::class.java)
        assertEquals(WorkInfo.State.CANCELLED, scheduled().single().state)
    }

    @Test
    fun theWorkerAsksThePlacedWidgetsToRenderAgain() {
        AppWidgetManager.getInstance(context).bindAppWidgetIdIfAllowed(7, component)
        val worker =
            TestListenableWorkerBuilder<WidgetRefreshWorker>(context)
                .setInputData(workDataOf(WidgetRefreshWorker.RECEIVER to TestProvider::class.java.name))
                .build()

        worker.doWork()

        val sent = updateBroadcasts().single()
        assertEquals(component, sent.component)
        assertArrayEquals(intArrayOf(7), sent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS))
    }

    @Test
    fun theReceiverSchedulesOnUpdateAndCancelsWhenTheLastWidgetGoes() {
        val receiver = TestReceiver()
        val work = {
            WorkManager.getInstance(context).getWorkInfosForUniqueWork(WidgetUpdates.workName(TestReceiver::class.java)).get()
        }

        receiver.onUpdate(context, AppWidgetManager.getInstance(context), intArrayOf())
        assertEquals(WorkInfo.State.ENQUEUED, work().single().state)

        receiver.onDisabled(context)
        assertEquals(WorkInfo.State.CANCELLED, work().single().state)
    }

    @Test
    fun nothingIsSentWhenNoWidgetIsPlaced() {
        WidgetUpdates.requestUpdate(context, TestProvider::class.java)

        assertEquals(emptyList<Intent>(), updateBroadcasts())
    }
}
