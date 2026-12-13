package io.github.tutushubham.access

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "Modify system settings". The app declares `android.permission.WRITE_SETTINGS`;
 * without that the state is [AccessState.Unavailable].
 *
 * The provider holds [screens], by default on [context]: keep it no longer than an Activity passed here.
 */
public fun writeSettingsAccess(
    context: Context,
    screens: SystemScreens = SystemScreens(context),
): AccessProvider {
    val app = context.applicationContext
    return writeSettingsAccess(app, screens) { Settings.System.canWrite(app) }
}

/** [canWrite] is separate so tests can answer for the platform. */
internal fun writeSettingsAccess(
    app: Context,
    screens: SystemScreens,
    canWrite: () -> Boolean,
): AccessProvider =
    SystemAccessProvider(AccessId.WriteSettings, screens, listOf(SystemScreen.WriteSettings)) {
        app.stateOf(Manifest.permission.WRITE_SETTINGS, canWrite)
    }

/**
 * "Usage access". The app declares `android.permission.PACKAGE_USAGE_STATS`;
 * without that the state is [AccessState.Unavailable].
 *
 * The provider holds [screens], by default on [context]: keep it no longer than an Activity passed here.
 */
public fun usageAccess(
    context: Context,
    screens: SystemScreens = SystemScreens(context),
): AccessProvider {
    val app = context.applicationContext
    // Some phones have no per-app page, so fall back to the list of apps.
    val targets = listOf(SystemScreen.UsageAccessForApp, SystemScreen.UsageAccessList)
    return SystemAccessProvider(AccessId.UsageAccess, screens, targets) {
        app.stateOf(Manifest.permission.PACKAGE_USAGE_STATS) { app.hasUsageStats() }
    }
}

private class SystemAccessProvider(
    override val id: AccessId,
    private val screens: SystemScreens,
    private val targets: List<SystemScreen>,
    private val read: () -> AccessState,
) : AccessProvider {
    private val current = MutableStateFlow(read())

    override val state: StateFlow<AccessState> = current.asStateFlow()

    override fun refresh() {
        current.value = read()
    }

    override fun request(): Boolean = current.value != AccessState.Unavailable && targets.any(screens::open)
}

private fun Context.stateOf(
    permission: String,
    granted: () -> Boolean,
): AccessState {
    // The PackageInfoFlags overload needs API 33.
    @Suppress("DEPRECATION")
    val info = packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
    return when {
        info.requestedPermissions?.contains(permission) != true -> AccessState.Unavailable
        granted() -> AccessState.Granted
        else -> AccessState.Needed
    }
}

// Deprecated in the newest SDK, but it behaves the same on every level from minSdk.
@Suppress("DEPRECATION")
private fun Context.hasUsageStats(): Boolean {
    val ops = getSystemService(AppOpsManager::class.java)
    return when (ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)) {
        AppOpsManager.MODE_ALLOWED -> {
            true
        }

        AppOpsManager.MODE_DEFAULT -> {
            checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        }

        else -> {
            false
        }
    }
}
