package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.tutushubham.model.Source

/** One line of a [ResultCard]: a label, a value that already carries its unit, and where the value came from. */
@Immutable
public data class ResultRow(
    val label: String,
    val value: String,
    val source: Source?,
)

/** Before-and-after or reading values, each with its [SourceLabel], read as one item with its label and value. */
@Composable
public fun ResultCard(
    rows: List<ResultRow>,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier.padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
        ) {
            title?.let {
                Text(it, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            val unavailable = stringResource(R.string.ds_source_unavailable)
            rows.forEach { row ->
                Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Text(row.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(row.value, style = MaterialTheme.typography.titleLarge.merge(DsTabularFigures))
                    // A value that already says it is not reported is not said twice.
                    if (row.source != null || row.value != unavailable) SourceLine(row.source)
                }
            }
        }
    }
}
