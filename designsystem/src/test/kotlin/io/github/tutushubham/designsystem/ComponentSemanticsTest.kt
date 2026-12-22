package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Touch target size, the group's mixed state and dismissing the sheet. */
@RunWith(RobolectricTestRunner::class)
class ComponentSemanticsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) =
        rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) { content() } }

    @Test
    fun aPartlySelectedGroupIsIndeterminate() {
        val selected = mutableStateOf(setOf("x"))
        show {
            SelectableList(
                groups = listOf(SelectableGroup("G", listOf(SelectableItem("x"), SelectableItem("y")))),
                selected = selected.value,
                onSelectionChange = { selected.value = it },
                row = { Text("row ${it.key}") },
            )
        }

        fun state() = rule.onNodeWithText("G").fetchSemanticsNode().config[SemanticsProperties.ToggleableState]
        assertEquals(ToggleableState.Indeterminate, state())
        rule.onNodeWithText("row y").performClick()
        assertEquals(ToggleableState.On, state())
    }

    @Test
    fun rowsHeadersAndSheetButtonsAreAtLeast48dpHigh() {
        show {
            Column {
                SelectableList(
                    groups = listOf(SelectableGroup("G", listOf(SelectableItem("x")))),
                    selected = emptySet(),
                    onSelectionChange = {},
                    row = { Text("row ${it.key}") },
                    modifier = Modifier.height(200.dp),
                )
                ConfirmSheetContent("Delete 1 file", listOf("1 MB"), onConfirm = {}, onCancel = {})
            }
        }
        rule.onNodeWithText("row x").assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("G").assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Cancel").assertHeightIsAtLeast(48.dp)
        rule.onNode(hasText("Delete 1 file") and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun dismissingTheSheetCallsOnDismissAndNotOnConfirm() {
        var dismissed = 0
        var confirmed = 0
        show { ConfirmSheet("Delete 1 file", listOf("1 MB"), onConfirm = { confirmed++ }, onDismiss = { dismissed++ }) }
        rule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .onFirst()
            .performSemanticsAction(SemanticsActions.Dismiss)
        rule.waitForIdle()
        assertEquals(1, dismissed)
        assertEquals(0, confirmed)
    }
}
