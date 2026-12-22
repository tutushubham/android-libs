package io.github.tutushubham.media

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import io.github.tutushubham.safety.Confirmation
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.time.Instant

/** Moves photos and videos to the trash, or deletes them, through [Safety] and the system's own dialog. */
public interface MediaRemover {
    /**
     * Removes what [confirmation] covers (keys are [MediaItem.uri] as text), at most
     * [MAX_ITEMS_PER_REQUEST] per system dialog. [confirm] launches the dialog and returns true only for
     * `RESULT_OK`; it is called once per chunk, and the first false stops the run. What was removed is
     * checked against MediaStore afterwards, and recorded in the safety history.
     *
     * Null, with nothing done, when [confirmation] was already used. If the caller is cancelled, what was
     * removed by then is still recorded before the cancellation is passed on.
     */
    public suspend fun remove(
        safety: Safety,
        confirmation: Confirmation,
        kind: RemovalKind,
        confirm: suspend (PendingIntent) -> Boolean,
    ): RemovalOutcome?
}

public fun MediaRemover(context: Context): MediaRemover = MediaStoreRemover(context.applicationContext.contentResolver)

private class Target(
    val uri: Uri,
    val id: Long,
    val video: Boolean,
)

private class Found(
    val video: Boolean?,
    val trashed: Boolean,
    val bytes: Long,
)

// One item and nothing wider: a collection, a folder of them or another provider never matches.
private val ITEM = Regex("content://media/[a-z0-9_-]+/(images|video)/media/([0-9]{1,18})")

private fun targetOf(key: String): Target? {
    val match = ITEM.matchEntire(key) ?: return null
    return Target(Uri.parse(key), match.groupValues[2].toLong(), match.groupValues[1] == "video")
}

private class MediaStoreRemover(
    private val resolver: ContentResolver,
) : MediaRemover {
    override suspend fun remove(
        safety: Safety,
        confirmation: Confirmation,
        kind: RemovalKind,
        confirm: suspend (PendingIntent) -> Boolean,
    ): RemovalOutcome? {
        var outcome = RemovalOutcome(kind)
        var cancellation: CancellationException? = null
        safety.execute(confirmation) { keys ->
            val targets = keys.mapNotNull(::targetOf).distinctBy { it.id }
            outcome = outcome.copy(rejected = keys.filter { targetOf(it) == null })
            var stopped = false
            for (chunk in targets.chunked(MAX_ITEMS_PER_REQUEST)) {
                if (stopped) {
                    outcome = outcome.add(untouched(ChunkStatus.Cancelled, chunk))
                    continue
                }
                var present = chunk
                var sizes = emptyMap<Long, Long>()
                var asked = false
                try {
                    val before = find(chunk)
                    if (before == null) {
                        outcome = outcome.add(untouched(ChunkStatus.Failed, chunk))
                        continue
                    }
                    present = chunk.filter { before[it.id].isStillThere(it, kind) }
                    outcome = outcome.copy(missing = outcome.missing + (chunk - present.toSet()).map { it.uri })
                    if (present.isEmpty()) continue
                    sizes = present.associate { it.id to before.getValue(it.id).bytes }
                    val request = withContext(Dispatchers.IO) { request(kind, present.map { it.uri }) }
                    asked = true
                    if (confirm(request)) {
                        outcome = outcome.add(verify(kind, present, sizes))
                    } else {
                        stopped = true
                        outcome = outcome.add(untouched(ChunkStatus.Cancelled, present))
                    }
                } catch (cancelled: CancellationException) {
                    cancellation = cancelled
                    stopped = true
                    // The dialog may have been approved before the caller went away: look.
                    outcome = outcome.add(if (asked) verify(kind, present, sizes) else untouched(ChunkStatus.Cancelled, present))
                } catch (_: Exception) {
                    outcome = outcome.add(if (asked) verify(kind, present, sizes) else untouched(ChunkStatus.Failed, present))
                }
            }
            outcome.toActionResult(Instant.now())
        } ?: return null
        cancellation?.let { throw it }
        currentCoroutineContext().ensureActive()
        return outcome
    }

    private fun RemovalOutcome.add(chunk: ChunkOutcome) = copy(chunks = chunks + chunk)

    private fun untouched(
        status: ChunkStatus,
        targets: List<Target>,
    ) = ChunkOutcome(status, emptyList(), targets.map { it.uri }, 0)

    private fun Found?.isStillThere(
        target: Target,
        kind: RemovalKind,
    ) = this != null && video == target.video && !(kind == RemovalKind.Trash && trashed)

    private fun request(
        kind: RemovalKind,
        uris: List<Uri>,
    ): PendingIntent =
        when (kind) {
            RemovalKind.Trash -> MediaStore.createTrashRequest(resolver, uris, true)
            RemovalKind.Delete -> MediaStore.createDeleteRequest(resolver, uris)
        }

    /** Removed only as far as MediaStore shows it; when it cannot be read, nothing is claimed. */
    private suspend fun verify(
        kind: RemovalKind,
        asked: List<Target>,
        sizes: Map<Long, Long>,
    ): ChunkOutcome =
        withContext(NonCancellable) {
            val after =
                try {
                    find(asked)
                } catch (_: Exception) {
                    null
                } ?: return@withContext untouched(ChunkStatus.Failed, asked)
            val (left, gone) = asked.partition { after[it.id].isStillThere(it, kind) }
            ChunkOutcome(
                status = if (left.isEmpty()) ChunkStatus.Removed else ChunkStatus.Failed,
                removed = gone.map { it.uri },
                notRemoved = left.map { it.uri },
                removedBytes = gone.sumOf { sizes.getValue(it.id) },
            )
        }

    /** The items MediaStore still has, trashed ones included, by id. Null when it does not answer. */
    private suspend fun find(targets: List<Target>): Map<Long, Found>? =
        withContext(Dispatchers.IO) {
            val query =
                Bundle().apply {
                    // Longs only, so nothing here can change the statement.
                    putString(
                        ContentResolver.QUERY_ARG_SQL_SELECTION,
                        "${FileColumns._ID} IN (${targets.joinToString(",") { it.id.toString() }})",
                    )
                    putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
                }
            val projection = arrayOf(FileColumns._ID, FileColumns.MEDIA_TYPE, FileColumns.IS_TRASHED, FileColumns.SIZE)
            resolver.query(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), projection, query, null)?.use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        val video =
                            when (cursor.getInt(1)) {
                                FileColumns.MEDIA_TYPE_IMAGE -> false
                                FileColumns.MEDIA_TYPE_VIDEO -> true
                                else -> null
                            }
                        put(cursor.getLong(0), Found(video, cursor.getInt(2) != 0, cursor.getLong(3).coerceAtLeast(0)))
                    }
                }
            }
        }
}
