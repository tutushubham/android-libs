package io.github.tutushubham.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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

/** Robolectric renders at 1 px per dp here, so pixels and dp match. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class HingeSafeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(fold: Fold?) =
        rule.setContent {
            CompositionLocalProvider(LocalFoldProvider provides MutableFoldProvider(fold)) {
                DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                    HingeSafe(Modifier.size(400.dp, 800.dp)) { Box(Modifier.fillMaxSize().testTag("child")) }
                }
            }
        }

    @Test
    fun fillsTheContainerWithoutAFold() {
        show(null)
        rule.onNodeWithTag("child").assertWidthIsEqualTo(400.dp).assertLeftPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun staysInTheLargerSideOfAVerticalFold() {
        show(Fold(IntRect(100, 0, 120, 800), FoldOrientation.Vertical, halfOpened = true))
        // safe zone 84..136, so the right side is 264 wide
        rule.onNodeWithTag("child").assertLeftPositionInRootIsEqualTo(136.dp).assertWidthIsEqualTo(264.dp)
    }

    @Test
    fun staysInTheLargerSideOfAHorizontalFold() {
        show(Fold(IntRect(0, 600, 400, 620), FoldOrientation.Horizontal, halfOpened = true))
        // safe zone 584..636, so the top side is 584 high
        rule.onNodeWithTag("child").assertTopPositionInRootIsEqualTo(0.dp).assertHeightIsEqualTo(584.dp)
    }

    @Test
    fun ignoresAFoldThatNeitherSeparatesNorOccludes() {
        show(Fold(IntRect(100, 0, 120, 800), FoldOrientation.Vertical, halfOpened = false, separating = false))
        rule.onNodeWithTag("child").assertWidthIsEqualTo(400.dp)
    }
}
