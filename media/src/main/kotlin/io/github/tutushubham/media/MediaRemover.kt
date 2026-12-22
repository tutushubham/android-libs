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
     * `RESULT_OK`; it is called once per chunk, and the first false or exception stops the run. What was
     * removed is checked against MediaStore afterwards, and recorded in the safety history.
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

public fun MediaRemover(context: Context): MediaRemover = MediaStoreRemover(context.applicationContext)

private class Target(
    val uri: Uri,
    val id: Long,
    val video: Boolean,
    val volume: String,
)

private class Found(
    val video: Boolean?,
    val volume: String?,
    val trashed: Boolean,
    val bytes: Long,
) {
    /** The `external` uri volume covers every external volume. */
    fun names(target: Target) =
        video == target.video && (volume == null || target.volume == MediaStore.VOLUME_EXTERNAL || target.volume == volume)
}

/** How things stood before the dialog: an item missing afterwards means something only if these still hold. */
private class Before(
    val found: Map<Long, Found>,
    val access: MediaAccess,
    val volumes: Set<String>,
)

// One item and nothing wider: a collection, a folder of them or another provider never matches.
private val ITEM = Regex("content://media/(?!internal/)([a-z0-9_-]+)/(images|video)/media/([0-9]{1,18})")

private fun targetOf(key: String): Target? {
    val match = ITEM.matchEntire(key) ?: return null
    val (volume, kind, id) = match.destructured
    return Target(Uri.parse(key), id.toLong(), kind == "video", volume)
}

private class MediaStoreRemover(
    private val context: Context,
) : MediaRemover {
    private val resolver: ContentResolver = context.contentResolver

    override suspend fun remove(
        safety: Safety,
        confirmation: Confirmation,
        kind: RemovalKind,
        confirm: suspend (PendingIntent) -> Boolean,
    ): RemovalOutcome? {
        var outcome = RemovalOutcome(kind)
        var cancellation: CancellationException? = null
        safety.execute(confirmation) { keys ->
            outcome = outcome.copy(rejected = keys.filter { targetOf(it) == null })
            // Every uri of one id stays together: which of them names the item is known only after looking.
            val byId = keys.mapNotNull(::targetOf).groupBy { it.id }.values
            var stopped: ChunkStatus? = null
            for (group in byId.chunked(MAX_ITEMS_PER_REQUEST)) {
                var present = group.flatMap { same -> same.distinctBy { it.video } }
                val halted = stopped
                if (halted != null) {
                    outcome = outcome.add(untouched(halted, present))
                    continue
                }
                var before: Before? = null
                var asked = false
                try {
                    val access = mediaAccessOf(context)
                    val volumes = MediaStore.getExternalVolumeNames(context)
                    val found = find(group.map { it.first().id })
                    if (found == null) {
                        outcome = outcome.add(untouched(ChunkStatus.Failed, present))
                        continue
                    }
                    before = Before(found, access, volumes)
                    val here = mutableListOf<Target>()
                    val gone = mutableListOf<Target>()
                    group.forEach { same ->
                        val (named, other) = same.partition { found[it.id].isStillThere(it, kind) }
                        // Further names of the same item are dropped; a uri that names nothing is missing.
                        here += named.take(1)
                        gone += other
                    }
                    present = here
                    outcome = outcome.copy(missing = outcome.missing + gone.map { it.uri })
                    if (present.isEmpty()) continue
                    val request = withContext(Dispatchers.IO) { request(kind, present.map { it.uri }) }
                    asked = true
                    if (confirm(request)) {
                        outcome = outcome.add(verify(kind, present, before, answered = true))
                    } else {
                        stopped = ChunkStatus.Cancelled
                        outcome = outcome.add(untouched(ChunkStatus.Cancelled, present))
                    }
                } catch (cancelled: CancellationException) {
                    cancellation = cancelled
                    stopped = ChunkStatus.Cancelled
                    // The dialog may still be up, and the user may still allow it.
                    outcome =
                        outcome.add(
                            if (asked) {
                                verify(kind, present, before!!, answered = false)
                            } else {
                                untouched(ChunkStatus.Cancelled, present)
                            },
                        )
                } catch (_: Exception) {
                    if (asked) stopped = ChunkStatus.Failed
                    outcome =
                        outcome.add(
                            if (asked) {
                                verify(kind, present, before!!, answered = true)
                            } else {
                                untouched(ChunkStatus.Failed, present)
                            },
                        )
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
    ) = this != null && names(target) && !(kind == RemovalKind.Trash && trashed)

    private fun request(
        kind: RemovalKind,
        uris: List<Uri>,
    ): PendingIntent =
        when (kind) {
            RemovalKind.Trash -> MediaStore.createTrashRequest(resolver, uris, true)
            RemovalKind.Delete -> MediaStore.createDeleteRequest(resolver, uris)
        }

    /**
     * Removed only as far as MediaStore shows it. A row that is no longer visible counts, unless the app's
     * access changed or its volume went away. Without an answer from the dialog, an item still there may yet go.
     */
    private suspend fun verify(
        kind: RemovalKind,
        asked: List<Target>,
        before: Before,
        answered: Boolean,
    ): ChunkOutcome =
        withContext(NonCancellable) {
            val unread = ChunkOutcome(ChunkStatus.Unverified, emptyList(), emptyList(), 0, asked.map { it.uri })
            try {
                val after = find(asked.map { it.id }) ?: return@withContext unread
                val sameAccess = mediaAccessOf(context) == before.access
                val volumes = MediaStore.getExternalVolumeNames(context)
                val removed = mutableListOf<Target>()
                val left = mutableListOf<Target>()
                val unknown = mutableListOf<Target>()
                asked.forEach { target ->
                    val now = after[target.id]
                    val volume = before.found.getValue(target.id).volume
                    val into =
                        when {
                            now.isStillThere(target, kind) -> if (answered) left else unknown
                            now != null -> removed
                            sameAccess && (volume !in before.volumes || volume in volumes) -> removed
                            else -> unknown
                        }
                    into += target
                }
                ChunkOutcome(
                    status =
                        when {
                            unknown.isNotEmpty() -> ChunkStatus.Unverified
                            left.isEmpty() -> ChunkStatus.Removed
                            else -> ChunkStatus.Failed
                        },
                    removed = removed.map { it.uri },
                    notRemoved = left.map { it.uri },
                    removedBytes = removed.sumOf { before.found.getValue(it.id).bytes },
                    unknown = unknown.map { it.uri },
                )
            } catch (_: Exception) {
                unread
            }
        }

    /** The items MediaStore shows this app, trashed ones included, by id. Null when it does not answer. */
    private suspend fun find(ids: List<Long>): Map<Long, Found>? =
        withContext(Dispatchers.IO) {
            val query =
                Bundle().apply {
                    // Longs only, so nothing here can change the statement.
                    putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${FileColumns._ID} IN (${ids.joinToString(",")})")
                    putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
                }
            val projection =
                arrayOf(FileColumns._ID, FileColumns.MEDIA_TYPE, FileColumns.IS_TRASHED, FileColumns.SIZE, FileColumns.VOLUME_NAME)
            resolver.query(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), projection, query, null)?.use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        val video =
                            when (cursor.getInt(1)) {
                                FileColumns.MEDIA_TYPE_IMAGE -> false
                                FileColumns.MEDIA_TYPE_VIDEO -> true
                                else -> null
                            }
                        val bytes = cursor.getLong(3).coerceAtLeast(0)
                        put(cursor.getLong(0), Found(video, cursor.getString(4), cursor.getInt(2) != 0, bytes))
                    }
                }
            }
        }
}
