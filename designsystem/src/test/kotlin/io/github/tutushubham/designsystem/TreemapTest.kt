package io.github.tutushubham.designsystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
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
class TreemapTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) =
        rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) { content() } }

    private val videos =
        TreemapItem(
            id = "videos",
            label = "Videos",
            value = 60.0,
            valueText = "60 GB",
            detail = "3 files",
            children =
                listOf(
                    TreemapItem("a", "Clip", 30.0, "30 GB"),
                    TreemapItem("b", "Film", 29.0, "29 GB"),
                    TreemapItem("kept", "Kept", 1.0, "1 GB", detail = "Protected", selectable = false),
                ),
        )
    private val items =
        listOf(
            videos,
            TreemapItem("photos", "Photos", 30.0, "30 GB"),
            TreemapItem("tiny", "Logs", 0.01, "10 MB"),
            TreemapItem("none", "Other", null, "Not reported"),
        )

    private var selected by mutableStateOf(emptySet<String>())
    private val emitted = mutableListOf<Set<String>>()

    private fun showMap(
        asList: Boolean = false,
        selection: Boolean = true,
    ) = show {
        Treemap(
            items,
            selected = selected,
            onSelectionChange =
                if (selection) {
                    { s: Set<String> ->
                        emitted.add(s)
                        selected = s
                    }
                } else {
                    null
                },
            asList = asList,
        )
    }

    private fun tile(label: String) = rule.onNode(hasText(label) and hasClickAction())

    private fun SemanticsNodeInteraction.area(): Float = getBoundsInRoot().let { (it.right - it.left).value * (it.bottom - it.top).value }

    @Test
    fun areasAreInProportionToValuesAndCoverTheBoundsWithoutOverlap() {
        val values = listOf(31.0, 18.0, 6.2, 1.6, 0.212)
        val rects = squarify(values, 400f, 300f)
        rects.zip(values).forEach { (rect, value) ->
            assertEquals(value / values.sum(), (rect.width * rect.height / (400f * 300f)).toDouble(), 1e-4)
            assertTrue(rect.left >= -0.01f && rect.top >= -0.01f && rect.right <= 400.01f && rect.bottom <= 300.01f)
        }
        rects.indices.forEach { i ->
            (i + 1 until rects.size).forEach { j ->
                val overlap = rects[i].intersect(rects[j])
                assertTrue("$i over $j", overlap.width <= 0.01f || overlap.height <= 0.01f)
            }
        }
    }

    @Test
    fun extremeValuesStillLayOutInsideTheBounds() {
        val rects = squarify(listOf(1e308, 1e308, 1e-9), 100f, 50f)
        assertEquals(3, rects.size)
        rects.forEach { assertTrue(it.right <= 100.01f && it.bottom <= 50.01f && !it.width.isNaN()) }
        assertEquals(1000, squarify(List(1000) { 1.0 }, 400f, 300f).size)
        assertTrue(squarify(listOf(1.0), 0f, 10f).isEmpty())
    }

    @Test
    fun tileAreasFollowTheValuesAndEveryItemIsSomewhere() {
        showMap(selection = false)
        val videosArea = rule.onNode(hasText("Videos") and hasClickAction()).area()
        val photosArea = rule.onNode(hasText("Photos") and hasText("30 GB")).area()
        // The 2dp gap takes a little more of the smaller tile.
        assertEquals(2f, videosArea / photosArea, 0.05f)
        // Too small to label, or no number: a row under the map.
        val map = videosArea + photosArea
        assertTrue(map > 100_000f)
        rule
            .onNode(hasText("Logs") and hasText("10 MB"))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(300.dp)
        rule.onNode(hasText("Other") and hasText("Not reported")).assertIsDisplayed()
    }

    @Test
    fun aGroupZoomsInAndBack() {
        showMap()
        tile("Clip").assertDoesNotExist()
        rule.onNode(hasContentDescription("Back")).assertDoesNotExist()
        tile("Videos").performClick()
        tile("Clip").assertIsDisplayed()
        tile("Photos").assertDoesNotExist()
        rule.onNode(hasText("Videos") and hasText("60 GB")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Back")).performClick()
        tile("Photos").assertIsDisplayed()
        tile("Clip").assertDoesNotExist()
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun aLeafTogglesAndAGroupIsSelectedWithoutItsLockedEntry() {
        showMap()
        tile("Photos").assertIsOff().performClick()
        assertEquals(setOf("photos"), selected)
        tile("Photos").assertIsOn().performClick()
        assertEquals(emptySet<String>(), selected)
        tile("Videos").performClick()
        rule.onNode(hasContentDescription("Select Videos")).assertIsOff().performClick()
        assertEquals(setOf("a", "b"), selected)
        rule.onNode(hasContentDescription("Select Videos")).assertIsOn()
        tile("Film").assertIsOn().performClick()
        assertEquals(setOf("a"), selected)
        rule.onNode(hasContentDescription("Select Videos")).assert(toggle(ToggleableState.Indeterminate))
        rule.onNode(hasContentDescription("Back")).performClick()
        rule.onNode(hasText("Videos") and hasClickAction()).assert(state("Partly selected"))
    }

    @Test
    fun aLockedIdIsNeverKeptOrToggled() {
        selected = setOf("kept", "a")
        showMap()
        rule.waitForIdle()
        assertEquals(setOf("a"), selected)
        assertEquals(1, emitted.size)
        tile("Videos").performClick()
        // Too small for a tile: its row is there, disabled.
        rule.onNode(hasText("Kept") and hasText("Protected")).assertIsNotEnabled().assertIsOff()
    }

    @Test
    fun theListSaysTheSameAndDoesTheSame() {
        showMap(asList = true)
        listOf("Videos" to "60 GB", "Photos" to "30 GB", "Logs" to "10 MB", "Other" to "Not reported").forEach { (label, value) ->
            rule.onNode(hasText(label) and hasText(value)).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
        rule.onNode(hasText("Videos") and hasText("3 files") and hasClickAction()).assertIsDisplayed()
        rule.onNode(hasContentDescription("Select Videos")).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(setOf("a", "b"), selected)
        rule.onNode(hasText("Photos")).performClick()
        assertEquals(setOf("a", "b", "photos"), selected)
        rule.onNode(hasText("Videos") and hasClickAction()).performClick()
        rule.onNode(hasText("Clip")).assertIsOn()
        rule.onNode(hasContentDescription("Back")).assertIsDisplayed()
    }

    @Test
    fun withoutSelectionThereIsNothingToToggle() {
        selected = setOf("photos")
        showMap(selection = false)
        rule.onNode(hasText("Photos") and hasClickAction()).assertDoesNotExist()
        rule.onNode(hasContentDescription("Select Videos")).assertDoesNotExist()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)).assertDoesNotExist()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h2000dp", fontScale = 2f)
    fun atLargeTextEveryItemIsARow() {
        showMap()
        listOf("Videos", "Photos", "Logs", "Other").forEach {
            rule.onNode(hasText(it) and hasClickAction()).assertIsDisplayed().assertWidthIsAtLeast(300.dp)
        }
    }

    @Test
    fun zoomSurvivesRecreationAndAWidthChange() {
        val restoration = StateRestorationTester(rule)
        var wide by mutableStateOf(true)
        restoration.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                Box(Modifier.width(if (wide) 400.dp else 280.dp)) { Treemap(items) }
            }
        }
        tile("Videos").performClick()
        wide = false
        rule.onNode(hasContentDescription("Back")).assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNode(hasContentDescription("Back")).assertIsDisplayed()
        rule.onNode(hasText("Clip")).assertIsDisplayed()
    }

    @Test
    fun aZoomedGroupThatIsGoneShowsItsParentAndEmptyDataWaits() {
        var shown by mutableStateOf(items)
        lateinit var state: TreemapState
        show {
            state = rememberTreemapState()
            Treemap(shown, state = state)
        }
        tile("Videos").performClick()
        shown = emptyList()
        rule.waitForIdle()
        assertTrue(state.zoomedIn)
        shown = items.drop(1)
        rule.waitForIdle()
        assertTrue(!state.zoomedIn)
        rule.onNode(hasText("Photos")).assertIsDisplayed()
    }

    @Test
    fun inAVerticalScrollItTakesItsFullHeight() {
        show { Column(Modifier.verticalScroll(rememberScrollState())) { Treemap(items) } }
        tile("Videos").assertIsDisplayed()
        rule.onNode(hasText("Videos") and hasClickAction()).assertHeightIsAtLeast(100.dp)
        rule.onNode(hasText("Other")).assertIsDisplayed()
    }

    @Test
    fun inAHorizontalScrollItKeepsAWidth() {
        show { Row(Modifier.horizontalScroll(rememberScrollState())) { Treemap(items) } }
        tile("Videos").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(100.dp)
        rule.onNode(hasText("Other")).assertWidthIsAtLeast(200.dp)
    }

    @Test
    fun inAShortWindowTheMapFitsAndTheLastOfManyRowsIsReachable() {
        val many = List(500) { TreemapItem("f$it", "File $it", 1.0, "1 MB") }
        show { Box(Modifier.height(200.dp)) { Treemap(many) } }
        rule.onNode(hasText("File 499")).assertDoesNotExist()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("File 499"))
        rule.onNode(hasText("File 499")).assertIsDisplayed()
    }

    @Test
    fun aGroupLowInTheListOpensAtItsTopAndBackReturnsToIt() {
        val groups =
            List(40) { g ->
                val children = List(40) { TreemapItem("g${g}f$it", "File $g.$it", (40 - it).toDouble(), "1 MB") }
                TreemapItem("g$g", "Group $g", (100 - g).toDouble(), "1 GB", children = children)
            }
        show { Box(Modifier.height(300.dp)) { Treemap(groups, asList = true) } }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Group 30"))
        rule.onNode(hasText("Group 30")).performClick()
        rule.onNode(hasContentDescription("Back")).assertIsDisplayed()
        rule.onNode(hasText("File 30.0")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Back")).performClick()
        rule.onNode(hasText("Group 30")).assertIsDisplayed()
    }

    @Test
    fun aRepeatedIdInABoundedListDoesNotCrash() {
        val twice = listOf(TreemapItem("x", "First", 2.0, "2 MB"), TreemapItem("x", "Second", 1.0, "1 MB"))
        show { Box(Modifier.height(300.dp)) { Treemap(twice, asList = true) } }
        rule.onNode(hasText("First")).assertIsDisplayed()
        rule.onNode(hasText("Second")).assertIsDisplayed()
    }

    private fun toggle(state: ToggleableState) = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state)

    private fun state(words: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, words)
}
