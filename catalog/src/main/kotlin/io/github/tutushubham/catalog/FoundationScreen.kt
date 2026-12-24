package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.HeroNumber
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.Tile

/** The screen background, the hero number and tiles, with sample values. */
@Composable
fun FoundationScreen() {
    ScreenBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
        ) {
            Text("Foundation (sample values)", style = MaterialTheme.typography.headlineSmall)
            HeroNumber("23", "storage free", Modifier.align(Alignment.CenterHorizontally), unit = "GB")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
                verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
            ) {
                Value("Battery", "82%", Modifier.weight(1f).widthIn(min = 150.dp), onClick = {})
                Value("Memory free", "2.9 GB", Modifier.weight(1f).widthIn(min = 150.dp))
            }
            Value("Cycle count", "Not reported", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Value(
    label: String,
    value: String,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
) {
    Tile(modifier, onClick) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = DsTokens.numbers.medium)
    }
}
