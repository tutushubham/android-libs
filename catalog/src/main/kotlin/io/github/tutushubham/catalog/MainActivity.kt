package io.github.tutushubham.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CatalogIndex(catalogEntries)
            }
        }
    }
}

@Composable
private fun CatalogIndex(entries: List<CatalogEntry>) {
    Scaffold { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(entries, key = { it.id.value }) { entry ->
                ListItem(
                    headlineContent = { Text(entry.id.value) },
                    supportingContent = { Text(entry.summary) },
                )
            }
        }
    }
}
