package io.github.tutushubham.designsystem

import android.content.Context
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class DsThemeTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun appliesTheSchemeItIsGiven() {
        val scheme = neutralColorScheme(darkTheme = false).copy(primary = Color.Red)
        var primary = Color.Unspecified
        rule.setContent { DsTheme(colorScheme = scheme, darkTheme = false) { primary = MaterialTheme.colorScheme.primary } }
        rule.waitForIdle()
        assertEquals(scheme.primary, primary)
    }

    @Test
    fun statusRolesFollowTheMode() {
        val dark = mutableStateOf(false)
        var status: StatusColors? = null
        rule.setContent {
            DsTheme(neutralColorScheme(dark.value), darkTheme = dark.value) { status = DsTokens.status }
        }
        rule.waitForIdle()
        assertEquals(LightStatusColors, status)
        dark.value = true
        rule.waitForIdle()
        assertEquals(DarkStatusColors, status)
    }

    @Test
    fun providesSpacingAndMotion() {
        var spacing: DsSpacing? = null
        var reduced = false
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                spacing = DsTokens.spacing
                reduced = DsTokens.reducedMotion
            }
        }
        rule.waitForIdle()
        assertEquals(16.dp, spacing?.m)
        assertEquals(48.dp, spacing?.touchTarget)
        assertTrue(reduced)
    }

    @Test
    fun readsTheSystemAnimationScale() {
        var reduced: Boolean? = null
        rule.setContent { reduced = systemReducedMotion() }
        rule.waitForIdle()
        assertEquals(false, reduced)
    }

    @Test
    fun followsAChangeOfTheAnimationScale() {
        val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        var reduced: Boolean? = null
        rule.setContent { reduced = systemReducedMotion() }
        rule.waitForIdle()
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        resolver.notifyChange(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), null)
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
        assertEquals(true, reduced)
    }

    @Test
    fun reducedMotionSnapsMovementAndKeepsAShortFade() {
        var spatial: FiniteAnimationSpec<Float>? = null
        var effects: FiniteAnimationSpec<Float>? = null
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                spatial = dsSpatialSpec()
                effects = dsEffectsSpec()
            }
        }
        rule.waitForIdle()
        assertTrue(spatial is SnapSpec)
        assertTrue(effects is TweenSpec)
    }

    @Test
    fun keepsTheWallpaperSchemeAcrossRecompositions() {
        val tick = mutableStateOf(0)
        val seen = mutableListOf<ColorScheme>()
        rule.setContent {
            val value = tick.value
            DsTheme(neutralColorScheme(false), darkTheme = false, dynamicColor = true) {
                val scheme = MaterialTheme.colorScheme
                SideEffect { if (value >= 0) seen.add(scheme) }
            }
        }
        rule.waitForIdle()
        tick.value = 1
        rule.waitForIdle()
        assertEquals(2, seen.size)
        assertSame(seen[0], seen[1])
    }
}
