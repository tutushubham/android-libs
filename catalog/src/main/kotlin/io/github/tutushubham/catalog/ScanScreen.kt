package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.EmptyState
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.scan.DeleteVerdict
import io.github.tutushubham.scan.FileTreeScanner
import io.github.tutushubham.scan.FoundFile
import io.github.tutushubham.scan.PathPolicy
import io.github.tutushubham.scan.ScanEvent
import io.github.tutushubham.scan.Scanner
import io.github.tutushubham.scan.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface ScanUi {
    data class Idle(
        val cancelled: Boolean = false,
    ) : ScanUi

    data class Scanning(
        val files: Int = 0,
        val bytes: Long = 0,
    ) : ScanUi

    data class Results(
        val files: List<FoundFile>,
        val unreadable: Int,
    ) : ScanUi

    data object Empty : ScanUi

    data class Error(
        val path: String,
    ) : ScanUi
}

private val SAMPLE =
    listOf(
        "notes.tmp" to 1_000,
        "logs/app.log" to 4_000,
        "cache/thumb.cache" to 20_000,
        "cache/installer.apk" to 150_000,
        "logs/old/video-part.bin" to 1_000_000,
        "backup.bin" to 2_000_000,
    )

private val POLICY_SAMPLES =
    listOf(
        "/storage/emulated/0/Download/setup.apk",
        "/storage/emulated/0/DCIM/Camera/a.jpg",
        "/storage/emulated/0/Android/data/com.other.app/cache/a.tmp",
        "/data/data/com.other.app/files/a",
    )

private fun verdictWords(verdict: DeleteVerdict) =
    when (verdict) {
        DeleteVerdict.Allowed -> "may be offered for deletion"
        DeleteVerdict.OutsideStorage -> "outside storage, never deleted"
        DeleteVerdict.StorageRoot -> "a storage root, never deleted"
        DeleteVerdict.OtherAppData -> "another app's data, never deleted"
        DeleteVerdict.UserMedia -> "user media, never deleted"
    }

private fun seed(dir: File) =
    SAMPLE.forEach { (path, size) ->
        val file = File(dir, path)
        if (file.length() != size.toLong()) {
            file.parentFile?.mkdirs()
            file.writeBytes(ByteArray(size))
        }
    }

/** Scans a sample folder in the app's own storage with `scan`; shows every state. Nothing is deleted. [scannerFor] lets tests hold a scan open. */
@Composable
fun ScanScreen(scannerFor: (File) -> Scanner = { FileTreeScanner(listOf(it)) }) {
    val context = LocalContext.current
    val sample = remember(context) { File(context.filesDir, "scan-sample") }
    val empty = remember(context) { File(context.filesDir, "scan-empty") }
    val policy = remember(context) { PathPolicy(context.packageName) }
    val scope = rememberCoroutineScope()
    var ui by remember { mutableStateOf<ScanUi>(ScanUi.Idle()) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun start(root: File) {
        job?.cancel()
        ui = ScanUi.Scanning()
        job =
            scope.launch {
                withContext(Dispatchers.IO) {
                    if (root == sample) seed(sample)
                    if (root == empty) root.mkdirs()
                }
                scannerFor(root).scan().collect { event ->
                    ui =
                        when (event) {
                            is ScanEvent.Progress -> {
                                ScanUi.Scanning(event.filesSeen, event.bytesSeen)
                            }

                            is ScanEvent.Finished -> {
                                when {
                                    event.files.isNotEmpty() -> {
                                        ScanUi.Results(
                                            event.files.sortedByDescending { it.sizeBytes },
                                            event.unreadable.size,
                                        )
                                    }

                                    event.unreadable.isNotEmpty() -> {
                                        ScanUi.Error(event.unreadable.first())
                                    }

                                    else -> {
                                        ScanUi.Empty
                                    }
                                }
                            }
                        }
                }
            }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        when (val state = ui) {
            is ScanUi.Idle -> {
                Text("Scans a sample folder in this app's own storage. Nothing is deleted.")
                if (state.cancelled) {
                    Text("Scan cancelled. No results kept.", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                Button(onClick = { start(sample) }) { Text("Scan sample folder") }
                OutlinedButton(onClick = { start(empty) }) { Text("Scan an empty folder") }
                OutlinedButton(onClick = { start(File(context.filesDir, "missing-folder")) }) { Text("Scan a missing folder") }
            }

            is ScanUi.Scanning -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(
                    "Scanned ${state.files} files, ${formatBytes(state.bytes)} so far",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                OutlinedButton(onClick = {
                    job?.cancel()
                    ui = ScanUi.Idle(cancelled = true)
                }) { Text("Cancel scan") }
            }

            is ScanUi.Results -> {
                Text(
                    "Found ${state.files.size} files, ${formatBytes(state.files.sumOf { it.sizeBytes })}",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (state.unreadable > 0) Text("${state.unreadable} folders could not be read, so this list may be incomplete.")
                state.files.forEach { file ->
                    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                        Text("${File(file.path).name}, ${formatBytes(file.sizeBytes)}")
                        Text(
                            file.path,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text("Delete allow-list", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                POLICY_SAMPLES.forEach { Text("$it: ${verdictWords(policy.canDelete(it))}") }
                OutlinedButton(onClick = { ui = ScanUi.Idle() }) { Text("Back") }
            }

            ScanUi.Empty -> {
                EmptyState(
                    title = "No files found",
                    reason = "The folder exists but holds no files.",
                    action = { OutlinedButton(onClick = { ui = ScanUi.Idle() }) { Text("Back") } },
                )
            }

            is ScanUi.Error -> {
                StateCard(
                    state = CardState.Blocked,
                    title = { Text("Could not read the folder") },
                    body = { Text(state.path) },
                    actions = { OutlinedButton(onClick = { ui = ScanUi.Idle() }) { Text("Back") } },
                )
            }
        }
    }
}
