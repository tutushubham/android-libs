package io.github.tutushubham.designsystem

import android.graphics.Bitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h2000dp-mdpi")
class FillCellTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(
        reduced: Boolean = false,
        content: @Composable () -> Unit,
    ) = rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = reduced) { content() } }

    @Composable
    private fun Cell(
        level: Float?,
        live: Boolean = false,
        words: String = "50%",
    ) = FillCell(level, live, Modifier.testTag("cell"), color = Color.Red, surfaceColor = Color.Red, terminal = false) { Text(words) }

    private fun rippling(value: Boolean) = SemanticsMatcher.expectValue(FillRippling, value)

    /** The share of the pixel rows of a column near the side that are the liquid's colour. */
    private fun filled(): Float {
        rule.waitForIdle()
        val bitmap: Bitmap = rule.onNodeWithTag("cell").captureToImage().asAndroidBitmap()
        // Inside the border and clear of the rounded corners' middle: the straight part of the side.
        val x = 20
        val inCell = (0 until bitmap.height).count { bitmap.getPixel(x, it) == android.graphics.Color.RED }
        val top = (0 until bitmap.height).firstOrNull { bitmap.getPixel(x, it) == android.graphics.Color.RED } ?: return 0f
        val bottom = (0 until bitmap.height).last { bitmap.getPixel(x, it) == android.graphics.Color.RED }
        return if (inCell == 0) 0f else (bottom - top + 1f) / bitmap.height
    }

    @Test
    fun onlyANumberFillsAndNeverPastFull() {
        assertNull(fillOf(null))
        assertNull(fillOf(Float.NaN))
        assertNull(fillOf(-0.1f))
        assertEquals(1f, fillOf(1.4f)!!, 0f)
        assertEquals(0.82f, fillOf(0.82f)!!, 0f)
    }

    @Test
    fun theRippleNeverMovesTheMeanOutOfTheCell() {
        assertEquals(6f, rippleAmplitude(130f, 260f, 6f), 0f)
        assertEquals(2f, rippleAmplitude(2f, 260f, 6f), 0f)
        assertEquals(1f, rippleAmplitude(259f, 260f, 6f), 0f)
        assertEquals(0f, rippleAmplitude(260f, 260f, 6f), 0f)
    }

    @Test
    fun theLiquidsHeightIsTheLevel() {
        var level by mutableStateOf<Float?>(0.75f)
        show { Box(Modifier.width(200.dp)) { Cell(level, words = "") } }
        assertEquals(0.75f, filled(), 0.06f)
        level = 0.3f
        assertEquals(0.3f, filled(), 0.06f)
        level = null
        assertEquals(0f, filled(), 0f)
        level = 0f
        assertEquals(0f, filled(), 0f)
    }

    @Test
    fun itRipplesOnlyWhileLiveWithSomethingToRipple() {
        var live by mutableStateOf(false)
        var level by mutableStateOf<Float?>(0.5f)
        show { Cell(level, live) }
        val cell = rule.onNodeWithTag("cell")
        cell.assert(rippling(false))
        live = true
        cell.assert(rippling(true))
        level = null
        cell.assert(rippling(false))
        level = 1f
        cell.assert(rippling(false))
        level = 0.5f
        live = false
        cell.assert(rippling(false))
    }

    @Test
    fun itDoesNotRippleWhenAnimationsAreOff() {
        show(reduced = true) { Cell(0.5f, live = true) }
        rule.onNodeWithTag("cell").assert(rippling(false))
    }

    @Test
    fun theCellIsOneStopWithItsWords() {
        show {
            FillCell(0.82f, live = true, Modifier.testTag("cell")) {
                Text("82%")
                Text("Charging")
            }
        }
        rule.onNodeWithTag("cell").assert(hasText("82%") and hasText("Charging"))
    }

    @Test
    @Config(qualifiers = "w400dp-h2000dp-mdpi", fontScale = 2f)
    fun itGrowsWithTheFontScale() {
        show { Cell(0.5f) }
        rule.onNodeWithTag("cell").assertWidthIsAtLeast(380.dp)
    }

    @Test
    fun itHasItsSizeInEitherScroll() {
        var sideways by mutableStateOf(true)
        show {
            if (sideways) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { Cell(0.5f) }
            } else {
                Box(Modifier.verticalScroll(rememberScrollState())) { Cell(0.5f) }
            }
        }
        rule.onNodeWithTag("cell").assertWidthIsAtLeast(160.dp).assertHeightIsAtLeast(260.dp)
        sideways = false
        rule.onNodeWithTag("cell").assertWidthIsEqualTo(200.dp).assertHeightIsAtLeast(260.dp)
    }
}
