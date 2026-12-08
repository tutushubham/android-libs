package io.github.tutushubham.device

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** A system settings screen an app may send the user to. */
public enum class SystemScreen(
    internal val action: String,
) {
    Display(Settings.ACTION_DISPLAY_SETTINGS),
    BatterySaver(Settings.ACTION_BATTERY_SAVER_SETTINGS),
    AllApps(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS),
    BatteryOptimization(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
}

public fun interface SystemScreens {
    /** Opens [screen]. False means this phone does not have it: say so to the user. */
    public fun open(screen: SystemScreen): Boolean
}

/** The [SystemScreens] of this phone. Pass an Activity to keep the screen in the app's task. */
public fun SystemScreens(context: Context): SystemScreens =
    SystemScreens { screen ->
        val intent = Intent(screen.action)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Starting and catching is reliable; asking first can say no because of package visibility.
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
