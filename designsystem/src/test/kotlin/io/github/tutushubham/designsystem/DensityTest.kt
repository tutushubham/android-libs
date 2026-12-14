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
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Three pixels per dp: folds are in pixels, margins and minimum sizes in dp, so mixing them up shows. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h800dp-xxhdpi")
class DensityTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        fold: Fold,
        content: @Composable () -> Unit,
    ) = rule.setContent {
        CompositionLocalProvider(LocalFoldProvider provides MutableFoldProvider(fold)) {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                Box(Modifier.size(900.dp, 800.dp)) { content() }
            }
        }
    }

    /** A 20dp hinge starting [leftDp] from the left. */
    private fun book(leftDp: Int) = Fold(IntRect(leftDp * 3, 0, (leftDp + 20) * 3, 2400), FoldOrientation.Vertical, halfOpened = true)

    private fun tabletop(topDp: Int) = Fold(IntRect(0, topDp * 3, 2700, (topDp + 20) * 3), FoldOrientation.Horizontal, halfOpened = true)

    @Composable
    private fun panes() =
        TwoPane(
            first = { Box(Modifier.fillMaxSize().testTag("first")) },
            second = { Box(Modifier.fillMaxSize().testTag("second")) },
            scrollPanes = false,
        )

    @Test
    fun theFoldMarginIs16dp() {
        show(book(400)) { panes() }
        // safe zone 384..436dp, plus the 24dp gutter
        rule.onNodeWithTag("first").assertWidthIsEqualTo(336.dp)
        rule.onNodeWithTag("second").assertLeftPositionInRootIsEqualTo(460.dp)
    }

    @Test
    fun aPaneUnder320dpStacks() {
        show(book(266)) { panes() }
        // the left side is 250dp (750px): over 320px, under 320dp
        rule.onNodeWithTag("second").assertLeftPositionInRootIsEqualTo(326.dp).assertTopPositionInRootIsEqualTo(424.dp)
    }

    @Test
    fun aTabletopRegionUnder96dpDoesNotSplit() {
        show(tabletop(76)) {
            TabletopLayout(
                top = { Box(Modifier.fillMaxWidth().height(40.dp).testTag("top")) },
                bottom = { Box(Modifier.fillMaxWidth().height(40.dp).testTag("bottom")) },
            )
        }
        // 60dp above the zone (180px): over 96px, under 96dp
        rule.onNodeWithTag("bottom").assertTopPositionInRootIsEqualTo(40.dp)
    }

    @Test
    fun hingeSafeUsesThe16dpMargin() {
        show(book(200)) { HingeSafe(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize().testTag("child")) } }
        rule.onNodeWithTag("child").assertLeftPositionInRootIsEqualTo(236.dp).assertWidthIsEqualTo(664.dp)
    }
}
