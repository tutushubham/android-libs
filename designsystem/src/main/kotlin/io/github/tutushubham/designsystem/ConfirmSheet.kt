package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The body of a [ConfirmSheet]: the [verb] as a heading, the [summary] lines (exact count and size), what is
 * [notAffected], whether there is an [undoNote], then Cancel and a confirm button that repeats the verb.
 * Cancel comes first so the confirm button is not where Cancel was in an earlier step.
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
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        Text(verb, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        summary.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
        notAffected?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        undoNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = DsTokens.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.s, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.heightIn(min = DsTokens.spacing.touchTarget)) { Text(cancelLabel) }
            Button(onClick = onConfirm, modifier = Modifier.heightIn(min = DsTokens.spacing.touchTarget)) { Text(verb) }
        }
    }
}

/** A modal bottom sheet that asks for the final confirmation of an action. The app owns every word. */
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
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier, shape = MaterialTheme.shapes.extraLarge) {
        ConfirmSheetContent(verb, summary, onConfirm, onDismiss, Modifier, notAffected, undoNote, cancelLabel)
    }
}
