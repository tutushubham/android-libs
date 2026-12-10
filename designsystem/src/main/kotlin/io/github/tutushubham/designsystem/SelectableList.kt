package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState

/** A row of a [SelectableList]. A locked row cannot be selected; [lockedReason] says why. */
@Immutable
public data class SelectableItem<K : Any>(
    val key: K,
    val lockedReason: String? = null,
) {
    val locked: Boolean get() = lockedReason != null
}

/** A titled group of rows; the group checkbox selects every unlocked row in it. */
@Immutable
public data class SelectableGroup<K : Any>(
    val title: String,
    val items: List<SelectableItem<K>>,
)

/**
 * A grouped list with per-row and per-group selection. Selection lives in the caller ([selected],
 * [onSelectionChange]). Each row's content comes from [row]; [totals] is a slot after the last group.
 * Locked rows are shown with a [LockedBadge], are disabled for accessibility, and never enter the selection: a
 * locked key in [selected] is shown unticked, left out of every set passed to [onSelectionChange], and reported
 * once by calling [onSelectionChange] with the selection minus the locked keys.
 */
@Composable
public fun <K : Any> SelectableList(
    groups: List<SelectableGroup<K>>,
    selected: Set<K>,
    onSelectionChange: (Set<K>) -> Unit,
    row: @Composable (SelectableItem<K>) -> Unit,
    modifier: Modifier = Modifier,
    totals: @Composable () -> Unit = {},
) {
    val lockedKeys = groups.flatMap { g -> g.items.filter { it.locked }.map { it.key } }.toSet()
    val unlockedSelected = selected - lockedKeys
    if (unlockedSelected.size != selected.size) {
        LaunchedEffect(selected, lockedKeys) { onSelectionChange(unlockedSelected) }
    }
    LazyColumn(modifier = modifier) {
        groups.forEach { group ->
            val unlocked =
                group.items
                    .filterNot { it.locked }
                    .map { it.key }
                    .toSet()
            val chosen = unlocked.intersect(unlockedSelected)
            val state =
                when {
                    chosen.isEmpty() -> ToggleableState.Off
                    chosen.size == unlocked.size -> ToggleableState.On
                    else -> ToggleableState.Indeterminate
                }
            item(key = "group:${group.title}") {
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = DsTokens.spacing.touchTarget)
                            .triStateToggleable(
                                state = state,
                                enabled = unlocked.isNotEmpty(),
                                role = Role.Checkbox,
                            ) {
                                onSelectionChange(
                                    if (state ==
                                        ToggleableState.On
                                    ) {
                                        unlockedSelected - unlocked
                                    } else {
                                        unlockedSelected + unlocked
                                    },
                                )
                            }.padding(horizontal = DsTokens.spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TriStateCheckbox(state = state, onClick = null, enabled = unlocked.isNotEmpty())
                    Text(
                        text = group.title,
                        modifier = Modifier.padding(start = DsTokens.spacing.s).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            items(group.items, key = { "row:${group.title}:${it.key}" }) { item ->
                val isSelected = item.key in unlockedSelected
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = DsTokens.spacing.touchTarget)
                            .toggleable(value = isSelected, enabled = !item.locked, role = Role.Checkbox) {
                                onSelectionChange(if (isSelected) unlockedSelected - item.key else unlockedSelected + item.key)
                            }.semantics { if (item.locked) disabled() }
                            .padding(horizontal = DsTokens.spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = isSelected, onCheckedChange = null, enabled = !item.locked)
                    Column(
                        modifier = Modifier.padding(start = DsTokens.spacing.s, top = DsTokens.spacing.xs, bottom = DsTokens.spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
                    ) {
                        row(item)
                        item.lockedReason?.let { LockedBadge(it) }
                    }
                }
            }
        }
        item(key = "totals") { totals() }
    }
}
