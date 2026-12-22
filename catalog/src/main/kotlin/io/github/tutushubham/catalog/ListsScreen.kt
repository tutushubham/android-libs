package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.ConfirmSheetContent
import io.github.tutushubham.designsystem.SelectableGroup
import io.github.tutushubham.designsystem.SelectableItem
import io.github.tutushubham.designsystem.SelectableList

private val sampleGroups =
    listOf(
        SelectableGroup(
            "Group one",
            listOf(
                SelectableItem("Item A"),
                SelectableItem("Item B"),
                SelectableItem("Item C", lockedReason = "In use right now"),
            ),
        ),
        SelectableGroup(
            "Group two",
            listOf(
                SelectableItem("Item D"),
                SelectableItem("An item with a name long enough to wrap when the font is large"),
            ),
        ),
        SelectableGroup("Group three", listOf(SelectableItem("Item F", lockedReason = "Protected by the system"))),
    )

/** A selectable list with locked rows and totals, and the confirm sheet body under it. */
@Composable
fun ListsScreen(
    initial: Set<String> = setOf("Item A"),
    readOnly: Boolean = false,
    listHeight: Dp = 420.dp,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        var selected by rememberSaveable { mutableStateOf(initial) }
        Column(modifier = Modifier.fillMaxSize()) {
            SelectableList(
                groups = sampleGroups,
                selected = selected,
                onSelectionChange = { selected = it },
                readOnly = readOnly,
                row = { Text(it.key, style = MaterialTheme.typography.bodyLarge) },
                modifier = Modifier.fillMaxWidth().height(listHeight),
                totals = {
                    Text(
                        "${selected.size} selected",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
            )
            // The sheet shows only while something is selected; Cancel clears the selection and so closes it.
            if (selected.isNotEmpty() && !readOnly) {
                HorizontalDivider()
                // Sample sizes: 24 MB per item. Real apps build this wording with plurals resources.
                val count = selected.size
                val items = if (count == 1) "1 item" else "$count items"
                ConfirmSheetContent(
                    verb = "Delete $items",
                    summary = listOf("$items, ${count * 24} MB"),
                    onConfirm = {},
                    // Cancel ends the confirmation: nothing is done and the selection is cleared.
                    onCancel = { selected = emptySet() },
                    notAffected = "Locked items and everything else stay as they are.",
                    undoNote = "This cannot be undone.",
                )
            }
        }
    }
}
