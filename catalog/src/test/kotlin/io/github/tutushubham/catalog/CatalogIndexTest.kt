package io.github.tutushubham.catalog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h2000dp")
class CatalogIndexTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsEveryEntry() {
        compose.setContent { MaterialTheme { CatalogIndex(catalogEntries) } }

        catalogEntries.forEach {
            compose.onNodeWithText(it.id.value).assertIsDisplayed()
            compose.onNodeWithText(it.summary).assertIsDisplayed()
        }
    }

    @Test
    fun screensRenderTheirContent() {
        compose.setContent {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) {
                TokensScreen()
                ComponentsScreen()
            }
        }

        compose.onNodeWithText("Status roles").assertExists()
        compose.onNodeWithText("StateCard").assertExists()
    }
}
