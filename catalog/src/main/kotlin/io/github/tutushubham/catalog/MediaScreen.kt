package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.media.Album
import io.github.tutushubham.media.MediaFile
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.scan.formatBytes
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val LARGE_BYTES = 100_000_000L

/** The albums `media` can see. The catalog declares no photo permission, so it lists none unless one is added. */
@Composable
fun MediaScreen() {
    val context = LocalContext.current
    val source = remember(context) { MediaSource(context) }
    val albums by remember(source) {
        source.albums().map<List<Album>, Result<List<Album>>> { Result.success(it) }.catch { emit(Result.failure(it)) }
    }.collectAsState(initial = null)
    val large by remember(source) {
        source.largest(LARGE_BYTES).map<List<MediaFile>, List<MediaFile>?> { it }.catch { emit(null) }
    }.collectAsState(initial = null)
    LazyColumn(Modifier.fillMaxSize().padding(DsTokens.spacing.m), verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s)) {
        item { Text("Access: ${source.access().name}") }
        val result = albums ?: return@LazyColumn
        val list = result.getOrNull()
        when {
            list == null -> item { Text("Could not read the media library") }
            list.isEmpty() -> item { Text("No albums visible") }
            else -> items(list, key = { it.id }) { Text("${it.name ?: "Unnamed"}: ${it.count} items, ${formatBytes(it.bytes)}") }
        }
        item { Text("Files of ${formatBytes(LARGE_BYTES)} and more: ${large?.size ?: "not read"}") }
        items(large.orEmpty(), key = { it.item.uri.toString() }) {
            Text("${it.folder.orEmpty()}${it.name ?: "Unnamed"}, ${formatBytes(it.item.bytes)}")
        }
    }
}
