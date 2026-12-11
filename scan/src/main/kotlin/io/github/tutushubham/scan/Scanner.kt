package io.github.tutushubham.scan

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.nio.file.Files

/** A source of files. Collecting [scan] runs it; cancelling the collector stops it. */
public interface Scanner {
    public fun scan(): Flow<ScanEvent>
}

/** What a scan reports while it runs, then once at the end. */
public sealed interface ScanEvent {
    /** Running totals so far. */
    public data class Progress(
        val filesSeen: Int,
        val bytesSeen: Long,
    ) : ScanEvent

    /** The files found, and the folders that could not be read, so an empty result is never mistaken for a clean one. */
    public data class Finished(
        val files: List<FoundFile>,
        val unreadable: List<String>,
    ) : ScanEvent
}

/** One file a scan found. */
public data class FoundFile(
    val path: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
)

/**
 * Walks [roots] on [dispatcher] (never the caller's thread) and reports the files [include] accepts. Symbolic links are
 * not followed. Cancellation is checked before every entry.
 */
public class FileTreeScanner(
    private val roots: List<File>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val include: (File) -> Boolean = { true },
) : Scanner {
    override fun scan(): Flow<ScanEvent> =
        flow {
            val found = mutableListOf<FoundFile>()
            val unreadable = mutableListOf<String>()
            var seen = 0
            var bytes = 0L
            val stack = ArrayDeque<File>()
            roots.forEach { root ->
                if (root.isDirectory) stack.addLast(root) else unreadable += root.path
            }
            while (stack.isNotEmpty()) {
                val dir = stack.removeLast()
                val entries = dir.listFiles()
                if (entries == null) {
                    unreadable += dir.path
                    continue
                }
                for (entry in entries) {
                    currentCoroutineContext().ensureActive()
                    if (Files.isSymbolicLink(entry.toPath())) continue
                    if (entry.isDirectory) {
                        stack.addLast(entry)
                        continue
                    }
                    if (!include(entry)) continue
                    val size = entry.length()
                    found += FoundFile(entry.path, size, entry.lastModified())
                    seen++
                    bytes += size
                    if (seen % PROGRESS_EVERY == 0) emit(ScanEvent.Progress(seen, bytes))
                }
            }
            emit(ScanEvent.Progress(seen, bytes))
            emit(ScanEvent.Finished(found.toList(), unreadable.toList()))
        }.flowOn(dispatcher)

    private companion object {
        const val PROGRESS_EVERY = 100
    }
}
