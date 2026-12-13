package io.github.tutushubham.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DsTheme(colorScheme = neutralColorScheme(isSystemInDarkTheme())) {
                var open by rememberSaveable { mutableStateOf(intent?.data?.lastPathSegment) }
                val entry = catalogEntries.firstOrNull { it.id.value == open }
                BackHandler(enabled = entry != null) { open = null }
                if (entry?.content != null) {
                    Scaffold { padding ->
                        Box(Modifier.fillMaxSize().padding(padding)) { entry.content.invoke() }
                    }
                } else {
                    CatalogIndex(catalogEntries, onOpen = { open = it.id.value })
                }
            }
        }
    }
}

@Composable
// The newer ListItem overload lays the rows out differently; move when this one is removed.
@Suppress("DEPRECATION")
fun CatalogIndex(
    entries: List<CatalogEntry>,
    onOpen: (CatalogEntry) -> Unit = {},
) {
    Scaffold { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(entries, key = { it.id.value }) { entry ->
                ListItem(
                    headlineContent = { Text(entry.id.value) },
                    supportingContent = { Text(entry.summary) },
                    modifier = if (entry.content != null) Modifier.clickable { onOpen(entry) } else Modifier,
                )
            }
        }
    }
}
