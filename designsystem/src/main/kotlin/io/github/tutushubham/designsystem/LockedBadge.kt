package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Marks an item that cannot be selected and says why in [text].
 *
 * Not a semantics merge boundary on purpose: inside a [SelectableList] row the reason joins the row's
 * merged label, so TalkBack reads it with the name. Do not add `mergeDescendants` here.
 */
@Composable
public fun LockedBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        // No merge of its own: inside a row, the reason must join the row's merged label (android-libs#36).
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DsTokens.spacing.s, vertical = DsTokens.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(DsTokens.spacing.m))
            Text(
                text = text,
                modifier = Modifier.padding(start = DsTokens.spacing.xs),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
