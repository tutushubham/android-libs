package io.github.tutushubham.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One pixel per dp (mdpi), so fold pixels and dp match. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h800dp-mdpi")
class PanesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        fold: Fold?,
        width: Int = 900,
        content: @Composable () -> Unit,
    ) = rule.setContent {
        CompositionLocalProvider(LocalFoldProvider provides MutableFoldProvider(fold)) {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                Box(Modifier.size(width.dp, 800.dp)) { content() }
            }
        }
    }

    private fun book(left: Int) = Fold(IntRect(left, 0, left + 20, 800), FoldOrientation.Vertical, halfOpened = true)

    private fun tabletop() = Fold(IntRect(0, 390, 900, 410), FoldOrientation.Horizontal, halfOpened = true)

    @Composable
    private fun panes() =
        TwoPane(
            first = { Box(Modifier.fillMaxSize().testTag("first")) },
            second = { Box(Modifier.fillMaxSize().testTag("second")) },
            scrollPanes = false,
        )

    @Test
    fun splitsAtTheFoldNotInTheMiddle() {
        show(book(left = 400)) { panes() }
        // safe zone 384..436: first pane 0..384, second 436..900, each inside 24dp gutters
        rule.onNodeWithTag("first").assertWidthIsEqualTo(336.dp)
        rule.onNodeWithTag("second").assertLeftPositionInRootIsEqualTo(460.dp).assertWidthIsEqualTo(416.dp)
    }

    @Test
    fun splitsByWidthWithoutAFold() {
        show(null) { panes() }
        // first pane 40% = 360dp
        rule.onNodeWithTag("first").assertWidthIsEqualTo(312.dp)
        rule.onNodeWithTag("second").assertLeftPositionInRootIsEqualTo(384.dp)
    }

    @Test
    fun stacksWhenAFoldLeavesAPaneUnder320() {
        show(book(left = 200)) { panes() }
        // safe zone 184..236, so the stack uses the 664dp right side
        rule.onNodeWithTag("first").assertTopPositionInRootIsEqualTo(24.dp).assertLeftPositionInRootIsEqualTo(260.dp)
        rule.onNodeWithTag("second").assertTopPositionInRootIsEqualTo(424.dp).assertWidthIsEqualTo(616.dp)
    }

    @Test
    fun stackedPanesNeverCrossAFoldWithBothSidesNarrow() {
        show(book(left = 295), width = 610) { panes() }
        // safe zone 279..331: sides of 279 and 279, the stack takes the first
        rule.onNodeWithTag("first").assertWidthIsEqualTo(231.dp)
        rule.onNodeWithTag("second").assertWidthIsEqualTo(231.dp).assertLeftPositionInRootIsEqualTo(24.dp)
    }

    @Test
    fun stacksWhenTheWindowIsTooNarrowForTwoPanes() {
        show(null, width = 500) { panes() }
        rule.onNodeWithTag("second").assertTopPositionInRootIsEqualTo(424.dp)
    }

    @Composable
    private fun tabletopLayout(topHeight: Int) =
        TabletopLayout(
            top = { Box(Modifier.fillMaxWidth().height(topHeight.dp).testTag("top")) },
            bottom = { Box(Modifier.fillMaxWidth().height(100.dp).testTag("bottom")) },
        )

    @Test
    fun tabletopPutsTopAboveAndBottomBelowTheFold() {
        show(tabletop()) { tabletopLayout(topHeight = 100) }
        // safe zone 374..426
        rule.onNodeWithTag("top").assertTopPositionInRootIsEqualTo(0.dp)
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(426.dp)
    }

    @Test
    fun tabletopFallsBackToOneColumnWhenTopDoesNotFit() {
        show(tabletop()) { tabletopLayout(topHeight = 600) }
        rule.onNodeWithTag("top").assertHeightIsEqualTo(600.dp)
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(600.dp)
    }

    @Test
    fun noTabletopPostureMeansOneColumn() {
        show(null) { tabletopLayout(topHeight = 100) }
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(100.dp)
    }
}
