package io.github.tutushubham.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import io.github.tutushubham.prefs.Settings

/** A user-visible moment that may be felt. One per event; none for scrolling or live updates. */
public enum class HapticEvent {
    ToggleOn,
    ToggleOff,

    /** The final confirm of an action, or an action that completed. */
    Confirm,

    /** An action failed or was blocked. */
    Reject,

    /** One step of a slider or preset. */
    SegmentTick,
    LongPress,
}

public fun interface Haptics {
    public fun perform(event: HapticEvent)
}

public fun interface Sound {
    /** An action completed. Never for errors, never on launch. */
    public fun completion()
}

/**
 * [Haptics] through [view]'s platform feedback, so the system touch-feedback setting is honoured and no
 * permission is needed. Silent when the app setting is off; with touch exploration (TalkBack) on, only
 * [HapticEvent.Confirm] and [HapticEvent.Reject] are felt. Holds [view]: keep it no longer than the view.
 */
public fun Haptics(
    view: View,
    settings: () -> Settings,
): Haptics {
    val accessibility = view.context.getSystemService(AccessibilityManager::class.java)
    return GatedHaptics(settings, { accessibility.isTouchExplorationEnabled }) { view.performHapticFeedback(it) }
}

/**
 * The system click through [view], only with the app setting on and the system's touch sounds enabled.
 * Holds [view]: keep it no longer than the view.
 */
public fun Sound(
    view: View,
    settings: () -> Settings,
): Sound = Sound { if (settings().sound) view.playSoundEffect(SoundEffectConstants.CLICK) }

internal class GatedHaptics(
    private val settings: () -> Settings,
    private val touchExploration: () -> Boolean,
    private val sdk: Int = Build.VERSION.SDK_INT,
    private val play: (Int) -> Unit,
) : Haptics {
    override fun perform(event: HapticEvent) {
        if (!settings().haptics) return
        if (touchExploration() && event != HapticEvent.Confirm && event != HapticEvent.Reject) return
        play(constantFor(event, sdk))
    }
}

@Suppress("InlinedApi") // Newer constants are only used from API 34.
internal fun constantFor(
    event: HapticEvent,
    sdk: Int,
): Int {
    val hasNew = sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    return when (event) {
        HapticEvent.ToggleOn -> if (hasNew) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.CONTEXT_CLICK
        HapticEvent.ToggleOff -> if (hasNew) HapticFeedbackConstants.TOGGLE_OFF else HapticFeedbackConstants.CONTEXT_CLICK
        HapticEvent.SegmentTick -> if (hasNew) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
        HapticEvent.Confirm -> HapticFeedbackConstants.CONFIRM
        HapticEvent.Reject -> HapticFeedbackConstants.REJECT
        HapticEvent.LongPress -> HapticFeedbackConstants.LONG_PRESS
    }
}
