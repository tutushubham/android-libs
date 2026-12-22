package io.github.tutushubham.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AdaptiveScaffold behaviour, and state kept by the layouts across fold changes and recreation. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h800dp-mdpi")
class AdaptiveStateTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val provider = MutableFoldProvider()
    private val selections = mutableListOf<Int>()
    private val width = mutableStateOf(400)
    private var selected by mutableIntStateOf(0)

    @Composable
    private fun counter(tag: String) {
        var count by rememberSaveable { mutableIntStateOf(0) }
        Text("$tag $count", Modifier.clickable { count++ })
    }

    private fun count(tag: String) = rule.onNodeWithText("$tag 0").performClick()

    private fun counted(tag: String) = rule.onNodeWithText("$tag 1").assertExists()

    @Composable
    private fun themed(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalFoldProvider provides provider) {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) { content() }
        }

    @Composable
    private fun scaffold() =
        themed {
            AdaptiveScaffold(
                destinations = listOf(DsDestination("Home") {}, DsDestination("More") {}),
                selected = selected,
                onSelect = {
                    selections += it
                    selected = it
                },
                info = AdaptiveInfo.of(width.value.dp, 800.dp),
            ) { counter("content") }
        }

    private fun item(label: String) = rule.onNodeWithText(label)

    @Test
    fun selectingReportsTheIndexAndMarksTheItem() {
        rule.setContent { scaffold() }
        item("Home").assertIsSelected()
        item("More").assertIsNotSelected().performClick()
        assertEquals(listOf(1), selections)
        item("More").assertIsSelected()
        item("Home").assertIsNotSelected()
    }

    @Test
    fun contentStateSurvivesBarToRail() {
        rule.setContent { scaffold() }
        count("content")
        // A bar puts the items side by side, a rail one above the other.
        assertEquals(item("Home").getBoundsInRoot().top, item("More").getBoundsInRoot().top)
        width.value = 900
        rule.waitForIdle()
        assertTrue(item("More").getBoundsInRoot().top >= item("Home").getBoundsInRoot().bottom)
        counted("content")
    }

    @Test
    fun contentStateSurvivesRecreation() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent { scaffold() }
        count("content")
        restoration.emulateSavedInstanceStateRestore()
        counted("content")
    }

    private fun vertical(left: Int) = Fold(IntRect(left, 0, left + 20, 800), FoldOrientation.Vertical, halfOpened = true)

    private fun horizontal() = Fold(IntRect(0, 390, 900, 410), FoldOrientation.Horizontal, halfOpened = true)

    @Test
    fun twoPaneKeepsStateAcrossFoldChanges() {
        rule.setContent { themed { TwoPane(first = { counter("first") }, second = { counter("second") }) } }
        count("first")
        count("second")
        listOf(vertical(400), vertical(200), horizontal(), null).forEach {
            provider.fold = it
            counted("first")
            counted("second")
        }
    }

    @Test
    fun hingeSafeKeepsStateAcrossFoldChanges() {
        rule.setContent { themed { HingeSafe(Modifier.fillMaxSize()) { counter("child") } } }
        count("child")
        listOf(vertical(400), horizontal(), null).forEach {
            provider.fold = it
            counted("child")
        }
    }

    @Test
    fun theLayoutsKeepSaveableStateThroughRecreation() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            themed {
                Column {
                    Box(Modifier.size(900.dp, 200.dp)) { TwoPane(first = { counter("first") }, second = { counter("second") }) }
                    Box(Modifier.size(900.dp, 200.dp)) { HingeSafe { counter("safe") } }
                    Box(Modifier.size(900.dp, 200.dp)) { TabletopLayout(top = { counter("top") }, bottom = { counter("bottom") }) }
                }
            }
        }
        val tags = listOf("first", "second", "safe", "top", "bottom")
        tags.forEach(::count)
        restoration.emulateSavedInstanceStateRestore()
        tags.forEach(::counted)
    }
}
