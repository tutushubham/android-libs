package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The two components around a tabletop fold, on a live change of posture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class TreemapPostureTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun theCellFitsAboveTheFoldAndTheZoomAndSelectionStayAcrossPostures() {
        val items = listOf(TreemapItem("g", "Group", 2.0, "2 GB", children = listOf(TreemapItem("a", "Clip", 2.0, "2 GB"))))
        val fold = Fold(IntRect(0, 400, 400, 400), FoldOrientation.Horizontal, halfOpened = true)
        var tabletop by mutableStateOf(true)
        var selected by mutableStateOf(emptySet<String>())
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                Box(Modifier.size(400.dp, 800.dp)) {
                    val state = rememberTreemapState()
                    TabletopLayout(
                        info = AdaptiveInfo.of(400.dp, 800.dp, if (tabletop) fold else null),
                        top = { FillCell(0.82f, live = false, Modifier.testTag("cell")) { Text("82%") } },
                        bottom = { Treemap(items, state = state, selected = selected, onSelectionChange = { selected = it }) },
                    )
                }
            }
        }
        val cell = rule.onNodeWithTag("cell").getBoundsInRoot()
        assertTrue("cell ends at ${cell.bottom}", cell.bottom <= 384.dp)
        rule.onNode(hasText("Group") and hasClickAction()).performClick()
        rule.onNode(hasText("Clip") and hasClickAction()).assertIsDisplayed()
        assertTrue(rule.onNode(hasContentDescription("Back")).getBoundsInRoot().top >= 416.dp)
        rule.onNode(hasText("Clip") and hasClickAction()).performClick()
        tabletop = false
        rule.onNode(hasText("Clip") and hasClickAction()).assertExists()
        rule.onNode(hasContentDescription("Back")).assertExists()
        assertTrue(selected == setOf("a"))
    }
}
