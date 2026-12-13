package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The body of a [ConfirmSheet]: the [verb] as a heading, the [summary] lines (exact count and size), what is
 * [notAffected], whether there is an [undoNote], then Cancel and a confirm button that repeats the verb.
 * Cancel comes first so the confirm button is not where Cancel was in an earlier step. In a bounded height the text
 * scrolls when it does not fit and the buttons stay pinned below it. [onConfirm] fires at most once per action
 * ([verb] and [summary]), and the button is then disabled.
 */
@Composable
public fun ConfirmSheetContent(
    verb: String,
    summary: List<String>,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    notAffected: String? = null,
    undoNote: String? = null,
    cancelLabel: String = stringResource(R.string.ds_cancel),
) {
    var confirmed by rememberSaveable(verb, summary) { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val boundedHeight = constraints.hasBoundedHeight
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
        ) {
            // Scroll the text only when the height is bounded; under a scrolling parent it takes its full height.
            val textModifier =
                if (boundedHeight) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier
            Column(modifier = textModifier, verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s)) {
                Text(verb, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                summary.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                notAffected?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                undoNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = DsTokens.spacing.s),
                horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.s, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.heightIn(min = DsTokens.spacing.touchTarget)) { Text(cancelLabel) }
                Button(
                    onClick = {
                        if (!confirmed) {
                            confirmed = true
                            onConfirm()
                        }
                    },
                    enabled = !confirmed,
                    modifier = Modifier.heightIn(min = DsTokens.spacing.touchTarget),
                ) { Text(verb) }
            }
        }
    }
}

/**
 * A modal bottom sheet that asks for the final confirmation of an action. The app owns every word. It opens fully
 * expanded; [onConfirm] fires at most once per showing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ConfirmSheet(
    verb: String,
    summary: List<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    notAffected: String? = null,
    undoNote: String? = null,
    cancelLabel: String = stringResource(R.string.ds_cancel),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
    ) {
        ConfirmSheetContent(verb, summary, onConfirm, onDismiss, Modifier, notAffected, undoNote, cancelLabel)
    }
}
