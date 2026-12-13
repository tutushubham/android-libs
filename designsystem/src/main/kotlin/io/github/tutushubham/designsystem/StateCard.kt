package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** The state a [StateCard] shows. The card knows nothing about what the state is a state of. */
public enum class CardState {
    Granted,

    /** Required to go on and not there yet. */
    Needed,
    Unavailable,
    Blocked,

    /** Optional and not on: skipped, denied or switched off. Neutral, not a warning. */
    Off,
}

private class StateStyle(
    val container: Color,
    val content: Color,
    val icon: ImageVector,
    val label: Int,
)

@Composable
private fun CardState.style(): StateStyle {
    val status = DsTokens.status
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        CardState.Granted -> {
            StateStyle(status.okContainer, status.onOkContainer, Icons.Filled.Check, R.string.ds_state_granted)
        }

        CardState.Needed -> {
            StateStyle(status.cautionContainer, status.onCautionContainer, Icons.Filled.Warning, R.string.ds_state_needed)
        }

        CardState.Unavailable -> {
            StateStyle(scheme.surfaceVariant, scheme.onSurfaceVariant, Icons.Filled.Info, R.string.ds_state_unavailable)
        }

        CardState.Blocked -> {
            StateStyle(status.blockedContainer, status.onBlockedContainer, Icons.Filled.Lock, R.string.ds_state_blocked)
        }

        CardState.Off -> {
            StateStyle(scheme.surfaceContainerHigh, scheme.onSurface, Icons.Filled.Close, R.string.ds_state_off)
        }
    }
}

/**
 * A card for one state with a title, a body and actions. The state is shown by icon and word, never colour alone.
 * A screen reader reads the word with the title as one heading. [stateLabel] replaces the default word.
 * Actions wrap onto further lines when they do not fit.
 */
@Composable
public fun StateCard(
    state: CardState,
    title: @Composable () -> Unit,
    body: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    stateLabel: String = stringResource(state.style().label),
    actions: @Composable RowScope.() -> Unit = {},
) {
    val style = state.style()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = style.container,
        contentColor = style.content,
    ) {
        Column(
            modifier = Modifier.padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) { heading() },
                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(style.icon, contentDescription = null, modifier = Modifier.size(DsTokens.spacing.m))
                    Text(
                        text = stateLabel,
                        modifier = Modifier.padding(start = DsTokens.spacing.xs),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                ProvideTextStyle(MaterialTheme.typography.titleMedium) { title() }
            }
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { body() }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
            ) { actions() }
        }
    }
}
