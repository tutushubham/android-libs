package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.EmptyState
import io.github.tutushubham.designsystem.LockedBadge
import io.github.tutushubham.designsystem.ResultCard
import io.github.tutushubham.designsystem.ResultRow
import io.github.tutushubham.designsystem.SourceLabel
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.model.Source

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** Every component in every state, with sample text that belongs to no app. */
@Composable
fun ComponentsScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Section("SourceLabel") {
                SourceLabel(Source.Reported)
                SourceLabel(Source.Measured)
                SourceLabel(Source.Estimate)
                SourceLabel(null)
                SourceLabel(Source.Measured, text = "A longer label that has to wrap when the font is large")
            }
            Section("StateCard") {
                StateCard(
                    CardState.Granted,
                    title = { Text("Access is on") },
                    body = { Text("Nothing more is needed.") },
                )
                StateCard(
                    CardState.Needed,
                    title = { Text("Access is needed") },
                    body = { Text("Open the settings page to turn it on.") },
                    actions = {
                        Button(onClick = {}) { Text("Open settings") }
                        OutlinedButton(onClick = {}) { Text("Not now") }
                    },
                )
                StateCard(
                    CardState.Unavailable,
                    title = { Text("Not on this phone") },
                    body = { Text("This phone does not report it.") },
                )
                StateCard(
                    CardState.Blocked,
                    title = { Text("Blocked by the system") },
                    body = { Text("The system does not allow it for this item.") },
                )
                StateCard(
                    CardState.Off,
                    title = { Text("Optional access is off") },
                    body = { Text("The rest works without it.") },
                    actions = { OutlinedButton(onClick = {}) { Text("Turn on") } },
                )
            }
            Section("ResultCard") {
                ResultCard(
                    title = "Before and after",
                    rows =
                        listOf(
                            ResultRow("Free storage", "312 MB", Source.Measured),
                            ResultRow("Temperature", "38 °C", Source.Reported),
                            ResultRow("Time left", "About 4 h", Source.Estimate),
                            ResultRow("Cycle count", "Not reported", null),
                        ),
                )
            }
            Section("LockedBadge") {
                LockedBadge("In use")
                LockedBadge("A longer reason that has to wrap when the font is large")
            }
            Section("EmptyState") {
                EmptyState("Nothing found", "No items match the current filter.")
                EmptyState(
                    "Nothing found",
                    "The scan finished and found no items.",
                    action = { OutlinedButton(onClick = {}) { Text("Scan again") } },
                )
            }
        }
    }
}
