package io.github.tutushubham.device

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display

/** The default display's current mode. */
public data class DisplayStatus(
    public val widthPixels: Int,
    public val heightPixels: Int,
    public val densityDpi: Int,
    public val refreshRateHz: Float,
)

public fun interface DisplayInfoReader {
    /** Null when the phone has no default display to ask. */
    public fun read(): DisplayStatus?
}

/** The [DisplayInfoReader] of this phone. Needs no permission. */
public fun DisplayInfoReader(context: Context): DisplayInfoReader {
    val app = context.applicationContext
    val manager = app.getSystemService(DisplayManager::class.java)
    return DisplayInfoReader {
        manager.getDisplay(Display.DEFAULT_DISPLAY)?.mode?.let {
            DisplayStatus(it.physicalWidth, it.physicalHeight, app.resources.configuration.densityDpi, it.refreshRate)
        }
    }
}
