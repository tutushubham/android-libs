package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tutushubham.model.Source

/**
 * Says where a number came from: reported by the phone, measured, or an estimate. A null [source] means the phone
 * does not report it. [text] replaces the default words; whether a number needs a label is the app's policy.
 */
@Composable
public fun SourceLabel(
    source: Source?,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    SourceLine(source, modifier.semantics(mergeDescendants = true) {}, text)
}

/** The label without its own screen reader stop, for a row that reads it with the value it qualifies. */
@Composable
internal fun SourceLine(
    source: Source?,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val label =
        text ?: stringResource(
            when (source) {
                Source.Reported -> R.string.ds_source_reported
                Source.Measured -> R.string.ds_source_measured
                Source.Estimate -> R.string.ds_source_estimate
                null -> R.string.ds_source_unavailable
            },
        )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (source == Source.Measured) Icons.Filled.Check else Icons.Filled.Info,
            contentDescription = null,
            modifier = Modifier.size(DsTokens.spacing.m),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            modifier = Modifier.padding(start = DsTokens.spacing.xs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
