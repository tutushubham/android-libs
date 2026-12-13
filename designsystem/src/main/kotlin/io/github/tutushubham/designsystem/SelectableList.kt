package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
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

/**
 * A titled group of rows; the group checkbox selects every unlocked row in it. [id] is what is remembered
 * about the group, such as being collapsed: set it when two groups can share a title or a title can change.
 */
@Immutable
public data class SelectableGroup<K : Any>(
    val title: String,
    val items: List<SelectableItem<K>>,
    val id: String = title,
)

/**
 * A grouped list with per-row and per-group selection. Selection lives in the caller ([selected],
 * [onSelectionChange]). Each row's content comes from [row]; [totals] is a slot after the last group.
 * Locked rows are shown with a [LockedBadge], are disabled for accessibility, and never enter the selection: a
 * locked key in [selected] is shown unticked, left out of every set passed to [onSelectionChange], and reported
 * once by calling [onSelectionChange] with the selection minus the locked keys.
 *
 * Each group header shows how many of its unlocked rows are selected and collapses its rows; a collapsed
 * group keeps its selection. With [readOnly] the rows and group checkboxes are dimmed and cannot be changed.
 * A key that is no longer in [groups] stays in [selected]: the caller removes it, so that nothing invisible is
 * counted or acted on.
 */
@Composable
public fun <K : Any> SelectableList(
    groups: List<SelectableGroup<K>>,
    selected: Set<K>,
    onSelectionChange: (Set<K>) -> Unit,
    row: @Composable (SelectableItem<K>) -> Unit,
    modifier: Modifier = Modifier,
    totals: @Composable () -> Unit = {},
    readOnly: Boolean = false,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    var collapsed by rememberSaveable { mutableStateOf(listOf<String>()) }
    val lockedKeys = groups.flatMap { g -> g.items.filter { it.locked }.map { it.key } }.toSet()
    val unlockedSelected = selected - lockedKeys
    if (unlockedSelected.size != selected.size) {
        LaunchedEffect(selected, lockedKeys) { onSelectionChange(unlockedSelected) }
    }
    LazyColumn(modifier = modifier, state = state, contentPadding = contentPadding) {
        // Titles and keys can repeat in real data; a repeated lazy key would crash the list.
        val used = mutableSetOf<String>()

        fun unique(base: String): String {
            var candidate = base
            var n = 1
            while (!used.add(candidate)) candidate = "$base#${++n}"
            return candidate
        }
        groups.forEach { group ->
            val unlocked =
                group.items
                    .filterNot { it.locked }
                    .map { it.key }
                    .toSet()
            val chosen = unlocked.intersect(unlockedSelected)
            val checked =
                when {
                    chosen.isEmpty() -> ToggleableState.Off
                    chosen.size == unlocked.size -> ToggleableState.On
                    else -> ToggleableState.Indeterminate
                }
            val expanded = group.id !in collapsed
            item(key = unique("group:${group.id}")) {
                GroupHeader(
                    title = group.title,
                    checked = checked,
                    selectedCount = chosen.size,
                    selectableCount = unlocked.size,
                    enabled = !readOnly && unlocked.isNotEmpty(),
                    dimmed = readOnly,
                    expanded = expanded,
                    onExpandChange = {
                        collapsed = if (group.id in collapsed) collapsed - group.id else collapsed + group.id
                    },
                    onToggle = {
                        onSelectionChange(
                            if (checked == ToggleableState.On) unlockedSelected - unlocked else unlockedSelected + unlocked,
                        )
                    },
                )
            }
            if (expanded) {
                group.items.forEach { item ->
                    item(key = unique("row:${group.id}:${item.key}")) {
                        val isSelected = item.key in unlockedSelected
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = DsTokens.spacing.touchTarget)
                                    .toggleable(value = isSelected, enabled = !readOnly && !item.locked, role = Role.Checkbox) {
                                        onSelectionChange(
                                            if (isSelected) unlockedSelected - item.key else unlockedSelected + item.key,
                                        )
                                    }.semantics { if (item.locked) disabled() }
                                    .padding(horizontal = DsTokens.spacing.m),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = isSelected, onCheckedChange = null, enabled = !readOnly && !item.locked)
                            Column(
                                modifier =
                                    Modifier.padding(start = DsTokens.spacing.s, top = DsTokens.spacing.xs, bottom = DsTokens.spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
                            ) {
                                // Only the content: the disabled checkbox is already dimmed, and the reason stays readable.
                                Column(
                                    modifier = Modifier.alpha(if (readOnly) DIMMED_ALPHA else 1f),
                                    verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
                                ) { row(item) }
                                item.lockedReason?.let { LockedBadge(it) }
                            }
                        }
                    }
                }
            }
        }
        item(key = "totals") { totals() }
    }
}

private const val DIMMED_ALPHA = 0.38f

@Composable
private fun GroupHeader(
    title: String,
    checked: ToggleableState,
    selectedCount: Int,
    selectableCount: Int,
    enabled: Boolean,
    dimmed: Boolean,
    expanded: Boolean,
    onExpandChange: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = DsTokens.spacing.touchTarget)
                    .triStateToggleable(state = checked, enabled = enabled, role = Role.Checkbox, onClick = onToggle)
                    .padding(horizontal = DsTokens.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TriStateCheckbox(state = checked, onClick = null, enabled = enabled)
            Column(modifier = Modifier.padding(start = DsTokens.spacing.s).alpha(if (dimmed) DIMMED_ALPHA else 1f)) {
                Text(text = title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                // A group with only locked rows has nothing to count.
                if (selectableCount > 0) {
                    Text(
                        text = stringResource(R.string.ds_group_selected, selectedCount, selectableCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        IconButton(onClick = onExpandChange) {
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription =
                    stringResource(if (expanded) R.string.ds_group_collapse else R.string.ds_group_expand, title),
            )
        }
    }
}
