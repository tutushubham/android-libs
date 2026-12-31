package io.github.tutushubham.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.FillCell
import io.github.tutushubham.designsystem.HeroNumber
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.Treemap
import io.github.tutushubham.designsystem.TreemapItem
import io.github.tutushubham.designsystem.rememberTreemapState

private fun files(
    prefix: String,
    vararg sizes: Int,
) = sizes.mapIndexed { i, size -> TreemapItem("$prefix$i", "$prefix ${i + 1}", size.toDouble(), "$size GB") }

private val sample =
    listOf(
        TreemapItem("videos", "Videos", 31.0, "31 GB", "214 files", children = files("Clip", 14, 9, 5, 3)),
        TreemapItem("photos", "Photos", 18.0, "18 GB", "3,020 files", children = files("Album", 8, 6, 4)),
        TreemapItem("downloads", "Downloads", 6.2, "6.2 GB"),
        TreemapItem("installers", "Installer files", 1.6, "1.6 GB"),
        TreemapItem("logs", "Logs, temp", 0.212, "212 MB"),
        TreemapItem("private", "Private data", null, "Not reported", "Not searched", selectable = false),
    )

/** The treemap, as a map and as a list, and the fill cell in its states, with sample values. */
@Composable
fun MapScreen() {
    var asList by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(listOf("installers", "Clip1")) }
    val state = rememberTreemapState()
    BackHandler(enabled = state.zoomedIn) { state.zoomOut() }
    ScreenBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
        ) {
            Text("Treemap (sample values)", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { asList = !asList }) { Text(if (asList) "Show as map" else "Show as list") }
            Treemap(
                sample,
                state = state,
                selected = selected.toSet(),
                onSelectionChange = { selected = it.toList() },
                asList = asList,
            )
            Text("Fill cell (sample values)", style = MaterialTheme.typography.headlineSmall)
            FillCell(0.82f, live = true, Modifier.align(Alignment.CenterHorizontally)) {
                HeroNumber("82%", "Charging · USB")
            }
            FillCell(0.04f, live = false, Modifier.align(Alignment.CenterHorizontally)) {
                HeroNumber("4%", "Discharging")
            }
            FillCell(null, live = false, Modifier.align(Alignment.CenterHorizontally), terminal = false) {
                Text("Level not reported", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
