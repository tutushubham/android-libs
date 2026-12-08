package io.github.tutushubham.haptics

import android.view.HapticFeedbackConstants
import io.github.tutushubham.prefs.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

class HapticsTest {
    private fun played(
        settings: Settings = Settings(),
        touchExploration: Boolean = false,
    ): List<Int> {
        val played = mutableListOf<Int>()
        val haptics = GatedHaptics({ settings }, { touchExploration }, sdk = 34) { played += it }
        HapticEvent.entries.forEach(haptics::perform)
        return played
    }

    @Test
    fun everyEventPlaysByDefault() {
        assertEquals(HapticEvent.entries.size, played().size)
    }

    @Test
    fun theAppSettingSilencesAll() {
        assertEquals(emptyList<Int>(), played(Settings(haptics = false)))
    }

    @Test
    fun touchExplorationKeepsOnlyConfirmAndReject() {
        assertEquals(
            listOf(HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.REJECT),
            played(touchExploration = true),
        )
    }

    @Test
    fun olderAndroidFallsBack() {
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, constantFor(HapticEvent.ToggleOn, 33))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constantFor(HapticEvent.SegmentTick, 33))
        assertEquals(HapticFeedbackConstants.TOGGLE_ON, constantFor(HapticEvent.ToggleOn, 34))
    }
}
