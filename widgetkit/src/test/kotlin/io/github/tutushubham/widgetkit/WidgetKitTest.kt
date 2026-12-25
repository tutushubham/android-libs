package io.github.tutushubham.widgetkit

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.color.DayNightColorProvider
import androidx.glance.testing.unit.assertHasClickAction
import androidx.glance.testing.unit.hasClickAction
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.time.Duration.Companion.seconds

private class TestAction(
    override val id: String,
    override val order: Int,
    private val display: Boolean = false,
    private val available: Boolean = true,
) : WidgetAction {
    override val label = if (display) android.R.string.cancel else android.R.string.ok
    override val spokenLabel = if (display) android.R.string.selectAll else android.R.string.copy
    override val icon = android.R.drawable.ic_menu_view

    override fun isAvailable(context: Context) = available

    override fun onClick(context: Context) = deepLinkAction(context, Uri.parse("app://open/$id"))
}

// The default is 2 s of real time, which composing six actions can pass on a busy machine.
private val TIMEOUT = 30.seconds

@RunWith(RobolectricTestRunner::class)
class WidgetKitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val open = TestAction("open", order = 2)
    private val display = TestAction("display", order = 1, display = true)

    @Test
    fun bridgeMapsBothSchemesByDayAndNight() {
        val colors =
            dsWidgetColors(
                lightColorScheme(primary = Color.Red, onSurface = Color.Green),
                darkColorScheme(primary = Color.Blue, onSurface = Color.Yellow),
            )

        val primary = colors.primary as DayNightColorProvider
        assertEquals(Color.Red, primary.day)
        assertEquals(Color.Blue, primary.night)
        val onSurface = colors.onSurface as DayNightColorProvider
        assertEquals(Color.Green, onSurface.day)
        assertEquals(Color.Yellow, onSurface.night)
    }

    @Test
    fun onlyPassedAndAvailableActionsAreShownInOrder() {
        val off = TestAction("off", order = 0, available = false)

        assertEquals(listOf(display, open), widgetActions(context, setOf(open, off, display)))
        assertEquals(emptyList<WidgetAction>(), widgetActions(context, emptySet()))
    }

    @Test
    fun duplicateIdsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            widgetActions(context, listOf(open, TestAction("open", order = 5)))
        }
    }

    @Test
    fun deepLinkStaysInTheApp() {
        val intent = deepLinkIntent(context, Uri.parse("app://open/x"))

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("app://open/x", intent.dataString)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun layoutFollowsTheSize() {
        assertEquals(WidgetLayout.Compact, widgetLayout(DpSize(219.dp, 300.dp)))
        assertEquals(WidgetLayout.Wide, widgetLayout(DpSize(220.dp, 129.dp)))
        assertEquals(WidgetLayout.Full, widgetLayout(DpSize(220.dp, 130.dp)))
    }

    @Test
    fun fullShowsLinesAndEveryButtonWithItsSpokenDestination() =
        render(DpSize(300.dp, 180.dp)) {
            onNode(hasText("82%")).assertExists()
            onNode(hasText("Updated 10:42")).assertExists()
            onNode(hasText("Cancel")).assertExists()
            onNode(hasContentDescription("Select all")).assertHasClickAction()
            onNode(hasContentDescription("Copy")).assertHasClickAction()
        }

    @Test
    fun wideDropsLabelsAndLinesButKeepsButtons() =
        render(DpSize(300.dp, 80.dp)) {
            onNode(hasText("82%")).assertExists()
            onNode(hasText("Updated 10:42")).assertDoesNotExist()
            onNode(hasText("Cancel")).assertDoesNotExist()
            onNode(hasContentDescription("Select all")).assertHasClickAction()
            onNode(hasContentDescription("Copy")).assertHasClickAction()
        }

    @Test
    fun compactShowsOnlyTheCompactAction() =
        render(DpSize(130.dp, 80.dp)) {
            onNode(hasText("Charging")).assertExists()
            onNode(hasContentDescription("Copy")).assertHasClickAction()
            onNode(hasContentDescription("Select all")).assertDoesNotExist()
        }

    @Test
    fun buttonsThatDoNotFitAtFullSizeAreLeftOut() {
        fun buttons(
            width: Int,
            height: Int,
        ) = fit(DpSize(width.dp, height.dp), 1f).buttons

        assertEquals(2, buttons(220, 80))
        assertEquals(3, buttons(232, 80))
        assertEquals(2, buttons(231, 80))
        assertEquals(4, buttons(220, 130))
        assertEquals(5, buttons(256, 130))
        assertEquals(1, buttons(130, 48))
        assertEquals(0, buttons(130, 47))
        assertEquals(0, buttons(300, 47))
    }

    @Test
    fun linesAndThenLabelsGiveWayToTheButtons() {
        assertEquals(Fit(WidgetLayout.Full, 5, 2, beside = true), fit(DpSize(300.dp, 130.dp), 1f))
        assertEquals(Fit(WidgetLayout.Full, 5, 2), fit(DpSize(300.dp, 150.dp), 1f))
        assertEquals(Fit(WidgetLayout.Full, 5, 1, beside = true), fit(DpSize(300.dp, 140.dp), 2f))
        assertEquals(WidgetLayout.Wide, fit(DpSize(300.dp, 139.dp), 2f).layout)
        assertEquals(WidgetLayout.Full, fit(DpSize(300.dp, 140.dp), 2f).layout)
    }

    @Test
    fun onlyTheButtonsThatFitAreDrawn() =
        runGlanceAppWidgetUnitTest(TIMEOUT) {
            setContext(context)
            setAppWidgetSize(DpSize(220.dp, 130.dp))
            val six = (1..6).map { TestAction("a$it", order = it) }
            provideComposable {
                StatusWidgetContent(title = "82%", lines = listOf("Charging", "Updated 10:42"), actions = six)
            }
            onAllNodes(hasClickAction()).assertCountEquals(4)
            onNode(hasText("Charging")).assertExists()
            onNode(hasText("Updated 10:42")).assertExists()
        }

    // The sizes a Nothing A063 launcher gives 4x2 and 2x1 cells.
    @Test
    fun launcherFourByTwoShowsBothLines() =
        render(DpSize(288.dp, 136.dp)) {
            onNode(hasText("Charging · 30.0 °C")).assertExists()
            onNode(hasText("Updated 10:42")).assertExists()
            onNode(hasText("Cancel")).assertExists()
        }

    @Test
    fun launcherTwoByOneShowsTheWholeStateOnTwoRows() =
        render(DpSize(136.dp, 61.dp)) {
            onNode(hasText("Charging")).assertExists()
            onNode(hasText("30.0 °C")).assertExists()
            onNode(hasContentDescription("Copy")).assertHasClickAction()
        }

    @Test
    fun compactLineSplitsOnlyWhenBothPartsFit() {
        val line = "Charging · 30.0 °C"

        assertTrue(compactText(line, 61.dp, 1f).small)
        assertEquals(2, compactText(line, 56.dp, 1f).rows.size)
        assertEquals(listOf(line), compactText(line, 55.dp, 1f).rows)
        assertEquals(listOf(line), compactText(line, 61.dp, 1.3f).rows)
        assertEquals(false, compactText(line, 70.dp, 1f).small)
    }

    private fun render(
        size: DpSize,
        lines: List<String> =
            if (size.height == 136.dp || size.height == 61.dp) {
                listOf("Charging · 30.0 °C", "Updated 10:42")
            } else {
                listOf("Charging", "Updated 10:42")
            },
        check: GlanceAppWidgetUnitTest.() -> Unit,
    ) = runGlanceAppWidgetUnitTest(TIMEOUT) {
        setContext(context)
        setAppWidgetSize(size)
        provideComposable {
            StatusWidgetContent(
                title = "82%",
                lines = lines,
                actions = widgetActions(context, listOf(open, display)),
                compactAction = open,
            )
        }
        check()
    }
}
