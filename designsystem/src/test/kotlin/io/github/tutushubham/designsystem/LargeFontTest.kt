package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 200% font as the system setting, so windows of their own (the sheet) get it too. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h2000dp", fontScale = 2f)
class LargeFontTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) =
        rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) { content() } }

    /** Laid out at 200%, with room for every line, and no part outside its parents. */
    private fun SemanticsNodeInteraction.assertNotCut() {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        assertEquals(2f, layout.layoutInput.density.fontScale)
        // Not hasVisualOverflow: the layout rebuilt for semantics can report a false width overflow.
        assertFalse("cut: $text", layout.didOverflowHeight)
        assertFalse("ellipsized: $text", (0 until layout.lineCount).any(layout::isLineEllipsized))
        val node = fetchSemanticsNode()
        assertEquals("clipped: $text", node.size.height.toFloat(), node.boundsInRoot.height, 0.5f)
        assertEquals("clipped: $text", node.size.width.toFloat(), node.boundsInRoot.width, 0.5f)
        assertIsDisplayed()
    }

    private fun assertNotCut(text: String) = rule.onNode(hasText(text) and !hasClickAction(), useUnmergedTree = true).assertNotCut()

    @Test
    fun cardsAndEmptyStateAreNotCut() {
        show {
            Column {
                StateCard(CardState.Blocked, title = { Text("Title") }, body = { Text("A longer body that wraps over several lines") })
                ResultCard(rows = listOf(ResultRow("Label", "1,200 MB", Source.Estimate)))
                EmptyState("Nothing found", "Because there is nothing to find.")
            }
        }
        listOf(
            "Blocked",
            "Title",
            "A longer body that wraps over several lines",
            "Label",
            "1,200 MB",
            "Estimate",
            "Nothing found",
            "Because there is nothing to find.",
        ).forEach(::assertNotCut)
    }

    @Test
    fun theConfirmSheetIsNotCut() {
        show { ConfirmSheet("Delete 12 files", listOf("48 MB will be removed"), onConfirm = {}, onDismiss = {}) }
        assertNotCut("48 MB will be removed")
        listOf("Cancel", "Delete 12 files").forEach {
            rule.onNode(hasText(it) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
        assertNotCut("Cancel")
    }
}
