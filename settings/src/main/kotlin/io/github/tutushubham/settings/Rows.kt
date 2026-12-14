package io.github.tutushubham.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.DsTokens

/** Widest a single column of text gets on a large screen. */
private val MaxColumn = 560.dp

/** A scrolling column, centred and at most [MaxColumn] wide. The scroll position survives recreation. */
@Composable
internal fun ScreenColumn(
    modifier: Modifier,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = MaxColumn).fillMaxWidth().verticalScroll(scroll)) { content() }
    }
}

@Composable
internal fun SectionHeader(title: String) {
    Text(
        title,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s)
                .semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Title over supporting text, with an optional control at the end. [modifier] carries the row's click or toggle. */
@Composable
internal fun RowBody(
    title: String,
    supporting: String?,
    modifier: Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = DsTokens.spacing.touchTarget)
            .padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s),
        horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) {
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * A row that does something when tapped, as the settings screen draws its own. For the rows an app puts in a
 * [SettingsSection]. The click and the words are one screen reader target.
 */
@Composable
public fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    RowBody(title, supporting, modifier.clickable(role = Role.Button, onClick = onClick))
}
