package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.AdaptiveScaffold
import io.github.tutushubham.designsystem.DsDestination
import io.github.tutushubham.designsystem.EmptyState
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo

private val destinations =
    listOf(
        DsDestination("First") { Icon(Icons.Filled.Home, contentDescription = null) },
        DsDestination("Second") { Icon(Icons.Filled.Star, contentDescription = null) },
        DsDestination("Third") { Icon(Icons.Filled.Settings, contentDescription = null) },
    )

/** The shell with a bar or rail: a list alone on a narrow window, beside a placeholder where two panes fit. */
@Composable
fun AdaptiveShellScreen(info: AdaptiveInfo = rememberAdaptiveInfo()) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    AdaptiveScaffold(destinations, selected, onSelect = { selected = it }, info = info) {
        val list = @Composable {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${destinations[selected].label} list", style = MaterialTheme.typography.titleMedium)
                repeat(4) { Text("Item ${it + 1}", style = MaterialTheme.typography.bodyLarge) }
            }
        }
        // One pane on a narrow window: a "nothing selected" placeholder belongs beside a list, not under it.
        if (info.widthClass == WidthClass.Compact && info.fold?.avoid != true) {
            Box(Modifier.padding(16.dp)) { list() }
        } else {
            TwoPane(info = info, first = { list() }, second = { EmptyState("Nothing selected", "Choose an item to see it here.") })
        }
    }
}
