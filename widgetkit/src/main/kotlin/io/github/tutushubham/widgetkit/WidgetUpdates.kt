package io.github.tutushubham.widgetkit

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** Asks widgets to render again, now or periodically. A widget is named by its receiver class. */
public object WidgetUpdates {
    public const val DEFAULT_INTERVAL_MINUTES: Long = 30

    /**
     * Refreshes every [intervalMinutes] until [cancel]. The system allows no less than 15 and may run later, so a
     * widget should show when its values were read.
     */
    public fun schedule(
        context: Context,
        receiver: Class<out AppWidgetProvider>,
        intervalMinutes: Long = DEFAULT_INTERVAL_MINUTES,
    ) {
        val request =
            PeriodicWorkRequestBuilder<WidgetRefreshWorker>(intervalMinutes, TimeUnit.MINUTES)
                .setInputData(workDataOf(WidgetRefreshWorker.RECEIVER to receiver.name))
                .build()
        WorkManager
            .getInstance(context)
            .enqueueUniquePeriodicWork(workName(receiver), ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    public fun cancel(
        context: Context,
        receiver: Class<out AppWidgetProvider>,
    ) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(receiver))
    }

    /** Renders the placed widgets of [receiver] again. Does nothing when none is placed. */
    public fun requestUpdate(
        context: Context,
        receiver: Class<out AppWidgetProvider>,
    ) {
        requestUpdate(context, ComponentName(context, receiver))
    }

    internal fun requestUpdate(
        context: Context,
        component: ComponentName,
    ) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(component)
        if (ids == null || ids.isEmpty()) return
        context.sendBroadcast(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .setComponent(component)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
        )
    }

    internal fun workName(receiver: Class<*>): String = "widgetkit.refresh.${receiver.name}"
}

internal class WidgetRefreshWorker(
    context: Context,
    parameters: WorkerParameters,
) : Worker(context, parameters) {
    override fun doWork(): Result {
        val receiver = inputData.getString(RECEIVER) ?: return Result.failure()
        WidgetUpdates.requestUpdate(applicationContext, ComponentName(applicationContext.packageName, receiver))
        return Result.success()
    }

    companion object {
        const val RECEIVER = "receiver"
    }
}

/**
 * A receiver whose widgets refresh every [refreshMinutes] while at least one is placed. The system restores the
 * widgets after a reboot or app update, and WorkManager restores the schedule.
 */
public abstract class RefreshingWidgetReceiver : GlanceAppWidgetReceiver() {
    protected open val refreshMinutes: Long
        get() = WidgetUpdates.DEFAULT_INTERVAL_MINUTES

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdates.schedule(context, javaClass, refreshMinutes)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetUpdates.cancel(context, javaClass)
    }
}
