package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.tutushubham.designsystem.Bar
import io.github.tutushubham.designsystem.BarChart
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.GaugeRing
import io.github.tutushubham.designsystem.HeroNumber
import io.github.tutushubham.designsystem.RingGauge
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.Sparkline
import io.github.tutushubham.designsystem.Tile

/** The ring gauge, sparkline and bar chart with sample values, including missing ones. */
@Composable
fun ChartsScreen() {
    ScreenBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
        ) {
            Text("Charts (sample values)", style = MaterialTheme.typography.headlineSmall)
            val colors = MaterialTheme.colorScheme
            RingGauge(
                listOf(
                    GaugeRing("Storage used", 0.82f, "82%", colors.primary),
                    GaugeRing("Memory used", 0.61f, "61%", colors.tertiary),
                    GaugeRing("Battery", 0.02f, "2%", colors.secondary),
                ),
            ) {
                HeroNumber("23", "storage free", unit = "GB")
            }
            RingGauge(
                listOf(
                    GaugeRing("Storage used", 1f, "100%", colors.primary),
                    GaugeRing("Memory", null, "Not reported", colors.tertiary),
                ),
            )
            Tile(Modifier.fillMaxWidth()) {
                Text("Temperature, with a gap", style = MaterialTheme.typography.labelLarge)
                Sparkline(
                    listOf(33.1f, 33.4f, 33.2f, 33.8f, null, 34f, 33.9f, 34.1f),
                    "Temperature since you opened this screen, 33.1 to 34.1 degrees",
                )
            }
            Tile(Modifier.fillMaxWidth()) {
                Text("Space freed", style = MaterialTheme.typography.labelLarge)
                BarChart(
                    listOf(
                        Bar("Jul", 0.9f, "0.9 GB"),
                        Bar("Aug", 0.4f, "0.4 GB"),
                        Bar("Sep", 1.7f, "1.7 GB"),
                        Bar("Oct", 0.01f, "10 MB"),
                        Bar("Nov", null, "Not reported"),
                        Bar("Dec", 2.8f, "2.8 GB"),
                    ),
                )
            }
        }
    }
}
