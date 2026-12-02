package dev.aifactory.template

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class HomeContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun incrementButtonRaisesCount() {
        composeRule.setContent {
            var count by remember { mutableIntStateOf(0) }
            HomeContent(count = count, onIncrement = { count++ })
        }
        composeRule.onNodeWithText("Template app: count = 0").assertExists()
        composeRule.onNodeWithText("Increment").performClick()
        composeRule.onNodeWithText("Template app: count = 1").assertExists()
    }
}
