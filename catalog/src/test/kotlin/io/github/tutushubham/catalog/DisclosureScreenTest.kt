package io.github.tutushubham.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// The sheet behaviour is tested in `disclosure`; this opens the catalog entry and checks its wiring. Robolectric
// reports usage access as granted, so the runtime permission is the one that shows a sheet here.
@RunWith(RobolectricTestRunner::class)
class DisclosureScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theDisclosureEntryOpensTheSheetAndShowsItsResult() {
        compose.setContent {
            DsTheme(
                colorScheme = neutralColorScheme(false),
                darkTheme = false,
                reducedMotion = true,
            ) { DisclosureScreen() }
        }

        compose.onNodeWithText("Ask for usage access").performClick()
        compose.onNodeWithText("Last result: Granted").assertExists()
        compose.onNodeWithText("Ask for notifications").performClick()
        compose.onNodeWithText("Allow notifications?").assertIsDisplayed()
        compose.onNodeWithText("Not now").performClick()
        compose.onNodeWithText("Last result: Declined").assertExists()
        compose.onNodeWithText("Allow notifications?").assertDoesNotExist()
    }
}
