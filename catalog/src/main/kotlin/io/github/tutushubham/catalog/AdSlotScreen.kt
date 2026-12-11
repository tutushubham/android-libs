package io.github.tutushubham.catalog

import androidx.compose.foundation.background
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

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
}

/** The frame with a fake creative, with none (zero height, between guides), and with a long label. */
@Composable
fun AdSlotScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            // No spacedBy: an empty slot is still a child, so the gaps would show. The frame brings its own 24dp clearance.
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Heading("With a creative")
            AdSlotFrame(modifier = Modifier.fillMaxWidth()) { FakeCreative(90) }
            Heading("No creative: zero height between the two guides")
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
            AdSlotFrame(modifier = Modifier.fillMaxWidth(), content = null)
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
            Heading("Empty content: zero height too")
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
            AdSlotFrame(modifier = Modifier.fillMaxWidth()) { Box(Modifier) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.primary))
            Heading("A long label")
            AdSlotFrame(modifier = Modifier.fillMaxWidth(), label = "A much longer label that has to wrap on a narrow screen") {
                FakeCreative(60)
            }
        }
    }
}
