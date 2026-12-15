package io.github.tutushubham.catalog

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// The screens are tested in `settings`; this opens the catalog entry and checks its wiring.
@RunWith(RobolectricTestRunner::class)
class AppSettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theSettingsEntryOpensHelp() {
        val entry = catalogEntries.single { it.id.value == "settings" }.content
        assertNotNull(entry)
        compose.setContent {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false, reducedMotion = true) { entry!!() }
        }
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("Haptics")).fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Help").performScrollTo().performClick()
        compose.onNodeWithText("Sample guide").performClick()
        compose.onNodeWithText("The catalog changes nothing on your phone.").assertExists()
    }
}
