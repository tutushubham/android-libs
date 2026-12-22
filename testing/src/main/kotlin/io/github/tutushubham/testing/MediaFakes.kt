package io.github.tutushubham.testing

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.tutushubham.media.Album
import io.github.tutushubham.media.ChunkOutcome
import io.github.tutushubham.media.ChunkStatus
import io.github.tutushubham.media.MAX_ITEMS_PER_REQUEST
import io.github.tutushubham.media.MediaAccess
import io.github.tutushubham.media.MediaItem
import io.github.tutushubham.media.MediaRemover
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.media.MediaType
import io.github.tutushubham.media.RemovalKind
import io.github.tutushubham.media.RemovalOutcome
import io.github.tutushubham.safety.Confirmation
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Duration

/** A photo or video taken [id] seconds after [testInstant], so a higher id is newer. */
public fun testMediaItem(
    id: Long,
    type: MediaType = MediaType.Image,
    bytes: Long = 1_000,
): MediaItem {
    val collection = if (type == MediaType.Video) "video" else "images"
    return MediaItem(
        id = id,
        uri = Uri.parse("content://media/external_primary/$collection/media/$id"),
        type = type,
        bytes = bytes,
        date = testInstant.plusSeconds(id),
        duration = if (type == MediaType.Video) Duration.ofSeconds(10) else null,
    )
}

/** A [MediaSource] over [library] (album id, also used as its name, to items), which a test may change. */
public class FakeMediaSource(
    albums: Map<String, List<MediaItem>> = emptyMap(),
    public var currentAccess: MediaAccess = MediaAccess.Full,
) : MediaSource {
    public val library: MutableStateFlow<Map<String, List<MediaItem>>> = MutableStateFlow(albums)

    override fun access(): MediaAccess = currentAccess

    override fun albums(): Flow<List<Album>> =
        library.map { albums ->
            albums
                .filterValues { it.isNotEmpty() }
                .map { (id, items) -> Album(id, id, items.size, items.sumOf { it.bytes }, items.maxBy { it.date }) }
                .sortedByDescending { it.cover.date }
        }

    override fun items(albumId: String): Flow<List<MediaItem>> = library.map { it[albumId].orEmpty().sortedByDescending(MediaItem::date) }

    /** Takes [uris] out of every album. */
    public fun remove(uris: Collection<Uri>) {
        library.update { albums -> albums.mapValues { (_, items) -> items.filterNot { it.uri in uris } } }
    }
}

/**
 * A [MediaRemover] over a [FakeMediaSource]: it goes through [Safety] and asks `confirm` once per chunk, like
 * the real one, and removes from [source] what was approved. Items in [failing] stay, and fail their chunk.
 */
public class FakeMediaRemover(
    private val context: Context,
    private val source: FakeMediaSource,
) : MediaRemover {
    public var failing: Set<Uri> = emptySet()

    override suspend fun remove(
        safety: Safety,
        confirmation: Confirmation,
        kind: RemovalKind,
        confirm: suspend (PendingIntent) -> Boolean,
    ): RemovalOutcome? {
        var outcome = RemovalOutcome(kind)
        safety.execute(confirmation) { keys ->
            val items =
                source.library.value.values
                    .flatten()
                    .associateBy { it.uri.toString() }
            outcome = outcome.copy(missing = keys.filter { it !in items }.map(Uri::parse))
            var stopped = false
            keys.mapNotNull(items::get).chunked(MAX_ITEMS_PER_REQUEST).forEach { chunk ->
                val approved = !stopped && confirm(PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE))
                stopped = !approved
                val (left, gone) = chunk.partition { !approved || it.uri in failing }
                source.remove(gone.map { it.uri })
                val status =
                    when {
                        !approved -> ChunkStatus.Cancelled
                        left.isEmpty() -> ChunkStatus.Removed
                        else -> ChunkStatus.Failed
                    }
                val result = ChunkOutcome(status, gone.map { it.uri }, left.map { it.uri }, gone.sumOf { it.bytes })
                outcome = outcome.copy(chunks = outcome.chunks + result)
            }
            outcome.toActionResult(testInstant)
        } ?: return null
        return outcome
    }
}
