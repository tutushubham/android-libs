package io.github.tutushubham.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdSlotFrame

@Composable
private fun FakeCreative(height: Int) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(height.dp)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text("Sample creative", color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

/**
 * The frame with a fake creative, with none (zero height, between guides), and with a long label. Each slot sits in a group with no
 * `spacedBy`, as callers must place it: the slot draws its own 24dp top clearance, shown between the guides when it has an ad.
 */
@Composable
fun AdSlotScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text("With a creative: 24dp clearance below the guide", style = MaterialTheme.typography.titleMedium)
            Guided { AdSlotFrame(modifier = Modifier.fillMaxWidth()) { FakeCreative(90) } }
            Text("No creative: zero height between the two guides", style = MaterialTheme.typography.titleMedium)
            Guided { AdSlotFrame(modifier = Modifier.fillMaxWidth(), content = null) }
            Text("Empty content: zero height too", style = MaterialTheme.typography.titleMedium)
            Guided { AdSlotFrame(modifier = Modifier.fillMaxWidth()) { Box(Modifier) } }
            Text("A long label", style = MaterialTheme.typography.titleMedium)
            Guided {
                AdSlotFrame(modifier = Modifier.fillMaxWidth(), label = "A much longer label that has to wrap on a narrow screen") {
                    FakeCreative(60)
                }
            }
        }
    }
}

/** [slot] between two 1dp guides, with no spacing of its own. */
@Composable
private fun Guided(slot: @Composable () -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
        slot()
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
    }
}
