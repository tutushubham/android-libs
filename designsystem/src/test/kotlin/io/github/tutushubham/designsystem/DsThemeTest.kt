package io.github.tutushubham.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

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
}
