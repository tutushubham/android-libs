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
import io.github.tutushubham.media.MediaFile
import io.github.tutushubham.media.MediaItem
import io.github.tutushubham.media.MediaRemover
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.media.MediaType
import io.github.tutushubham.media.RemovalKind
import io.github.tutushubham.media.RemovalOutcome
import io.github.tutushubham.safety.Confirmation
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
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

    /** Change it to stand for a rebuilt MediaStore database. */
    public var currentVersion: String = "1"

    override suspend fun version(): String = currentVersion

    override fun access(): MediaAccess = currentAccess

    override fun albums(): Flow<List<Album>> =
        library.map { albums ->
            albums
                .filterValues { it.isNotEmpty() }
                .map { (id, items) -> Album(id, id, items.size, items.sumOf { it.bytes }, items.maxBy { it.date }) }
                .sortedByDescending { it.cover.date }
        }

    override fun items(albumId: String): Flow<List<MediaItem>> = library.map { it[albumId].orEmpty().sortedByDescending(MediaItem::date) }

    /** Names a file `<id>.jpg` or `<id>.mp4` in a folder named after its album. */
    override fun largest(minBytes: Long): Flow<List<MediaFile>> =
        library.map { albums ->
            albums
                .flatMap { (album, items) ->
                    items.filter { it.bytes >= minBytes }.map { item ->
                        val extension = if (item.type == MediaType.Video) "mp4" else "jpg"
                        MediaFile(item, "${item.id}.$extension", "$album/")
                    }
                }.sortedWith(compareByDescending<MediaFile> { it.item.bytes }.thenByDescending { it.item.id })
        }

    /** Takes [uris] out of every album. */
    public fun remove(uris: Collection<Uri>) {
        library.update { albums -> albums.mapValues { (_, items) -> items.filterNot { it.uri in uris } } }
    }
}

private val ITEM = Regex("content://media/(?!internal/)([a-z0-9_-]+)/(images|video)/media/([0-9]{1,18})")

/**
 * A [MediaRemover] over a [FakeMediaSource]: it goes through [Safety] and asks `confirm` once per chunk, like
 * the real one, and removes from [source] what was approved. Items in [failing] stay, and fail their chunk.
 * Items in [unverified] leave [source] but are reported as unknown. A false or throwing `confirm`, or a
 * cancelled caller, stops the run.
 */
public class FakeMediaRemover(
    private val context: Context,
    private val source: FakeMediaSource,
) : MediaRemover {
    public var failing: Set<Uri> = emptySet()
    public var unverified: Set<Uri> = emptySet()

    override suspend fun remove(
        safety: Safety,
        confirmation: Confirmation,
        kind: RemovalKind,
        confirm: suspend (PendingIntent) -> Boolean,
    ): RemovalOutcome? {
        var outcome = RemovalOutcome(kind)
        var cancellation: CancellationException? = null
        safety.execute(confirmation) { keys ->
            val items =
                source.library.value.values
                    .flatten()
                    .associateBy { it.uri.toString() }
            val found = mutableListOf<MediaItem>()
            val missing = mutableListOf<Uri>()
            val rejected = mutableListOf<String>()
            keys.forEach { key ->
                val match = ITEM.matchEntire(key)
                if (match == null) {
                    rejected += key
                } else {
                    val (volume, kind, id) = match.destructured
                    // The `external` volume names the same item as the item's own volume.
                    val item =
                        items[key] ?: items.values.firstOrNull {
                            volume == "external" && it.id == id.toLong() && (it.type == MediaType.Video) == (kind == "video")
                        }
                    if (item == null) missing += Uri.parse(key) else found += item
                }
            }
            outcome = outcome.copy(missing = missing, rejected = rejected)
            var stopped: ChunkStatus? = null
            for (chunk in found.distinctBy { it.uri }.chunked(MAX_ITEMS_PER_REQUEST)) {
                val halted = stopped
                if (halted != null) {
                    outcome = outcome.add(chunk, halted)
                    continue
                }
                try {
                    if (confirm(PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE))) {
                        val unknown = chunk.filter { it.uri in unverified }
                        val (left, gone) = (chunk - unknown.toSet()).partition { it.uri in failing }
                        source.remove((gone + unknown).map { it.uri })
                        val status =
                            when {
                                unknown.isNotEmpty() -> ChunkStatus.Unverified
                                left.isEmpty() -> ChunkStatus.Removed
                                else -> ChunkStatus.Failed
                            }
                        outcome = outcome.add(left, status, gone, unknown)
                    } else {
                        stopped = ChunkStatus.Cancelled
                        outcome = outcome.add(chunk, ChunkStatus.Cancelled)
                    }
                } catch (cancelled: CancellationException) {
                    cancellation = cancelled
                    stopped = ChunkStatus.Cancelled
                    outcome = outcome.add(emptyList(), ChunkStatus.Unverified, unknown = chunk)
                } catch (_: Exception) {
                    stopped = ChunkStatus.Failed
                    outcome = outcome.add(chunk, ChunkStatus.Failed)
                }
            }
            outcome.toActionResult(testInstant)
        } ?: return null
        cancellation?.let { throw it }
        return outcome
    }

    private fun RemovalOutcome.add(
        left: List<MediaItem>,
        status: ChunkStatus,
        gone: List<MediaItem> = emptyList(),
        unknown: List<MediaItem> = emptyList(),
    ): RemovalOutcome {
        val chunk =
            ChunkOutcome(status, gone.map { it.uri }, left.map { it.uri }, gone.sumOf { it.bytes }, unknown.map { it.uri })
        return copy(chunks = chunks + chunk)
    }
}
