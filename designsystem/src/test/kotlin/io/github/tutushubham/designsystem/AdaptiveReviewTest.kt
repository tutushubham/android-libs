package io.github.tutushubham.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Right-to-left, offset containers, scrolling parents and fold changes. One pixel per dp (mdpi). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h800dp-mdpi")
class AdaptiveReviewTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val provider = MutableFoldProvider()

    private fun show(
        fold: Fold?,
        width: Int = 900,
        height: Int = 800,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) {
        provider.fold = fold
        rule.setContent {
            CompositionLocalProvider(LocalFoldProvider provides provider) {
                DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                    Box(Modifier.size(width.dp, height.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides direction) { content() }
                    }
                }
            }
        }
    }

    private fun vertical(left: Int) = Fold(IntRect(left, 0, left + 20, 800), FoldOrientation.Vertical, halfOpened = true)

    private fun horizontal(halfOpened: Boolean = true) =
        Fold(IntRect(0, 390, 900, 410), FoldOrientation.Horizontal, halfOpened = halfOpened, separating = true)

    @Composable
    private fun child(tag: String) = Box(Modifier.fillMaxSize().testTag(tag))

    @Composable
    private fun block(
        tag: String,
        height: Int = 100,
    ) = Box(Modifier.fillMaxWidth().height(height.dp).testTag(tag))

    @Test
    fun rightToLeftPanesStayOffTheHinge() {
        show(vertical(400), direction = LayoutDirection.Rtl) {
            TwoPane(first = { child("first") }, second = { child("second") }, scrollPanes = false)
        }
        rule.onNodeWithTag("first").assertLeftPositionInRootIsEqualTo(460.dp).assertWidthIsEqualTo(416.dp)
        rule.onNodeWithTag("second").assertLeftPositionInRootIsEqualTo(24.dp).assertWidthIsEqualTo(336.dp)
    }

    @Test
    fun rightToLeftHingeSafeStaysOffTheHinge() {
        show(vertical(100), width = 400, direction = LayoutDirection.Rtl) {
            HingeSafe(Modifier.fillMaxSize()) { child("child") }
        }
        rule.onNodeWithTag("child").assertLeftPositionInRootIsEqualTo(136.dp).assertWidthIsEqualTo(264.dp)
    }

    @Test
    fun anOffsetContainerTranslatesTheFold() {
        show(vertical(400)) {
            HingeSafe(Modifier.offset(x = 100.dp).size(800.dp)) { child("child") }
        }
        // safe zone 384..436 in the window is 284..336 locally; the right side is larger
        rule.onNodeWithTag("child").assertLeftPositionInRootIsEqualTo(436.dp).assertWidthIsEqualTo(464.dp)
    }

    @Test
    fun hingeSafeInAScrollingParentStillAvoidsAVerticalHinge() {
        show(vertical(400)) {
            Box(Modifier.verticalScroll(rememberScrollState())) { HingeSafe { block("child") } }
        }
        rule.onNodeWithTag("child").assertLeftPositionInRootIsEqualTo(436.dp).assertWidthIsEqualTo(464.dp)
    }

    @Test
    fun tabletopLayoutSplitsAtAFlatSeparatingFold() {
        show(horizontal(halfOpened = false)) { TabletopLayout(top = { block("top") }, bottom = { block("bottom") }) }
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(426.dp)
    }

    @Test
    fun twoPaneUsesAHorizontalFoldAsTheBoundary() {
        show(horizontal()) { TwoPane(first = { child("first") }, second = { child("second") }, scrollPanes = false) }
        rule.onNodeWithTag("first").assertHeightIsEqualTo(326.dp).assertWidthIsEqualTo(852.dp)
        rule.onNodeWithTag("second").assertTopPositionInRootIsEqualTo(450.dp).assertHeightIsEqualTo(326.dp)
    }

    @Test
    fun aContainerEndingAtTheFoldKeepsTheBottomVisible() {
        show(horizontal(), height = 400) { TabletopLayout(top = { block("top") }, bottom = { block("bottom") }) }
        rule.onNodeWithTag("bottom").assertHeightIsEqualTo(100.dp).assertTopPositionInRootIsEqualTo(100.dp)
    }

    @Test
    fun foldingKeepsRememberedState() {
        var created = 0
        show(null) {
            TabletopLayout(
                top = { block("top") },
                bottom = {
                    remember { ++created }
                    block("bottom")
                },
            )
        }
        rule.waitForIdle()
        provider.fold = horizontal()
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(426.dp)
        provider.fold = null
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(100.dp)
        assertEquals(1, created)
    }

    @Test
    fun aLazyBottomWorksFoldedAndUnfolded() {
        show(null) {
            TabletopLayout(
                scrollBottom = false,
                top = { block("top") },
                bottom = { LazyColumn(Modifier.testTag("list")) { items(100) { block("row$it", 50) } } },
            )
        }
        rule.onNodeWithTag("list").assertTopPositionInRootIsEqualTo(100.dp).assertHeightIsEqualTo(700.dp)
        provider.fold = horizontal()
        rule.onNodeWithTag("list").assertTopPositionInRootIsEqualTo(426.dp).assertHeightIsEqualTo(374.dp)
    }
}
