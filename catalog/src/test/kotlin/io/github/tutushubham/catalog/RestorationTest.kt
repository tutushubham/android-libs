package io.github.tutushubham.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The access screen, and what survives the activity being recreated. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h2000dp")
class RestorationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun theAccessScreenShowsEveryAccessAndStaysOpenThroughRecreation() {
        compose.onNodeWithText("access").performClick()

        fun assertShown() =
            listOf("WriteSettings", "UsageAccess").forEach {
                compose.onNodeWithText("$it: ", substring = true).assertIsDisplayed()
                compose.onNodeWithText("Open $it").assertIsDisplayed()
            }
        assertShown()
        compose.activityRule.scenario.recreate()
        assertShown()
    }

    @Test
    fun theFeatureBackStackSurvivesActivityRecreation() {
        compose.onNodeWithText("feature-api").performClick()
        compose.onNodeWithText("Battery (PS)").performClick()
        compose.onNodeWithText("Open Battery detail").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Detail of Battery").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Screen of Battery").assertExists()
    }

    @Test
    fun theListSelectionSurvivesActivityRecreation() {
        compose.onNodeWithText("designsystem: lists and sheets").performClick()
        compose.onNodeWithText("Item B").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Item B").assertIsOn()
        // The confirm sheet counts the selection; the list's totals row may be scrolled out.
        compose.onNodeWithText("2 items, 48 MB").assertExists()
    }
}
