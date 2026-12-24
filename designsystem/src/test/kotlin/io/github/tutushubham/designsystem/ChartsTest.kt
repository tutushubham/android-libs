package io.github.tutushubham.designsystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h2000dp")
class ChartsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) =
        rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) { content() } }

    private val rings =
        listOf(
            GaugeRing("Storage used", 0.82f, "82%", Color.Red),
            GaugeRing("Battery", null, "Not reported", Color.Blue),
        )

    private val bars = listOf(Bar("Jul", 2f, "2 GB"), Bar("Aug", 0f, "0 B"), Bar("Sep", null, "Not reported"))

    @Test
    fun anArcWithItsCapsCoversExactlyTheFraction() {
        val cap = 3f
        val half = arcOf(0.5f, cap)!!
        assertEquals(-90f + cap, half.start, 0.001f)
        assertEquals(180f, half.sweep + 2 * cap, 0.001f)
        val tiny = arcOf(0.01f, cap)!!
        assertEquals(3.6f, tiny.sweep, 0.001f)
        assertEquals(false, tiny.round)
        assertEquals(360f, arcOf(1.4f, cap)!!.sweep, 0.001f)
        assertNull(arcOf(0f, cap))
    }

    @Test
    fun onlyFiniteNumbersFromZeroAreDrawn() {
        assertNull(Float.NaN.drawable())
        assertNull(Float.POSITIVE_INFINITY.drawable())
        assertNull((-1f).drawable())
        assertNull((null as Float?).drawable())
        assertEquals(0f, 0f.drawable()!!, 0f)
    }

    @Test
    fun aMissingReadingLeavesAGapAndTheLargestIsOnTop() {
        val runs = sparkRuns(listOf(1f, 3f, null, Float.NaN, 2f))
        assertEquals(listOf(listOf(Offset(0f, 1f), Offset(0.25f, 0f)), listOf(Offset(1f, 0.5f))), runs)
        assertEquals(listOf(listOf(Offset(0f, 0.5f), Offset(1f, 0.5f))), sparkRuns(listOf(5f, 5f)))
        assertEquals(listOf(listOf(Offset(0.5f, 0.5f))), sparkRuns(listOf(5f)))
        assertTrue(sparkRuns(listOf(null, null)).isEmpty())
        assertTrue(sparkRuns(emptyList()).isEmpty())
    }

    @Test
    fun theGaugeIsOneStopWithItsCentreAndLegend() {
        show { RingGauge(rings) { Text("23 GB") } }
        rule
            .onNode(hasText("23 GB") and hasText("Storage used 82%") and hasText("Battery Not reported"))
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h2000dp", fontScale = 2f)
    fun atLargeTextTheGaugeShowsRows() {
        show { RingGauge(rings) { Text("23 GB") } }
        rule
            .onNode(hasText("23 GB") and hasText("Storage used") and hasText("82%") and hasText("Not reported"))
            .assertIsDisplayed()
        rule.onNode(hasText("Storage used 82%")).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w160dp-h2000dp")
    fun aNarrowGaugeShowsRows() {
        show { RingGauge(rings) }
        rule.onNode(hasText("Storage used") and hasText("82%")).assertIsDisplayed()
    }

    @Test(expected = IllegalArgumentException::class)
    fun aGaugeHasAtMostThreeRings() {
        show { RingGauge(List(4) { rings.first() }) }
        rule.waitForIdle()
    }

    @Test
    fun theBarChartSaysEveryLabelAndValueAsOneStop() {
        show { BarChart(bars) }
        val node = rule.onNode(hasContentDescription("Jul: 2 GB. Aug: 0 B. Sep: Not reported"))
        node.assertIsDisplayed()
        node.assertHeightIsAtLeast(96.dp)
        assertNull(node.fetchSemanticsNode().config.firstOrNull { it.key == SemanticsProperties.Text })
    }

    @Test
    @Config(qualifiers = "w400dp-h2000dp", fontScale = 2f)
    fun theBarChartStillSaysEverythingAsRows() {
        show { BarChart(bars) }
        rule.onNode(hasContentDescription("Jul: 2 GB. Aug: 0 B. Sep: Not reported")).assertIsDisplayed()
    }

    @Test
    fun aBarChartInAHorizontalScrollStillHasASlotForEveryBar() {
        show {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                BarChart(bars)
                Sparkline(listOf(1f, 2f), "Readings")
            }
        }
        rule.onNode(hasContentDescription("Jul: 2 GB. Aug: 0 B. Sep: Not reported")).assertWidthIsAtLeast(128.dp)
        rule.onNode(hasContentDescription("Readings")).assertWidthIsAtLeast(96.dp)
    }

    @Test
    @Config(qualifiers = "w400dp-h2000dp", fontScale = 2f)
    fun rowsInAHorizontalScrollKeepAWidth() {
        show {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                BarChart(bars)
                RingGauge(rings)
            }
        }
        rule.onNode(hasContentDescription("Jul: 2 GB. Aug: 0 B. Sep: Not reported")).assertWidthIsAtLeast(240.dp)
        rule.onNode(hasText("Storage used")).assertWidthIsAtLeast(240.dp)
    }

    @Test
    fun emptyChartsDrawNothingAndDoNotFail() {
        show {
            BarChart(emptyList())
            Sparkline(emptyList(), "No readings")
        }
        rule.onNode(hasContentDescription("No readings")).assertIsDisplayed()
    }
}
