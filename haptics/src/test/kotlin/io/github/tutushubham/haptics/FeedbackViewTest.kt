package io.github.tutushubham.haptics

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import io.github.tutushubham.prefs.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The public factories, on a real view. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32, 35, 36])
class FeedbackViewTest {
    private class SoundView(
        context: Context,
    ) : View(context) {
        val sounds = mutableListOf<Int>()

        override fun playSoundEffect(soundConstant: Int) {
            sounds += soundConstant
        }
    }

    private val app = RuntimeEnvironment.getApplication()
    private val view = SoundView(app)

    private fun last() = shadowOf(view).lastHapticFeedbackPerformed()

    @Test
    fun hapticsReachTheViewAndFollowTheSetting() {
        var settings = Settings(haptics = false)
        val haptics = Haptics(view) { settings }
        val before = last()

        haptics.perform(HapticEvent.LongPress)
        assertEquals(before, last())
        settings = Settings()
        haptics.perform(HapticEvent.LongPress)
        assertEquals(HapticFeedbackConstants.LONG_PRESS, last())
    }

    @Test
    fun talkBackTurnedOnLaterSilencesMinorEvents() {
        val haptics = Haptics(view) { Settings() }
        haptics.perform(HapticEvent.Reject)
        shadowOf(app.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)

        haptics.perform(HapticEvent.LongPress)
        assertEquals(HapticFeedbackConstants.REJECT, last())
        haptics.perform(HapticEvent.Confirm)
        assertEquals(HapticFeedbackConstants.CONFIRM, last())
    }

    @Test
    fun soundIsOffByDefaultAndFollowsTheSetting() {
        var settings = Settings()
        val sound = Sound(view) { settings }

        sound.completion()
        assertEquals(emptyList<Int>(), view.sounds)
        settings = Settings(sound = true)
        sound.completion()
        assertEquals(listOf(SoundEffectConstants.CLICK), view.sounds)
    }
}
