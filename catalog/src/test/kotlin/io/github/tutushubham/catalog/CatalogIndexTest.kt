package io.github.tutushubham.catalog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
}
