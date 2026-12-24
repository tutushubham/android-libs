package io.github.tutushubham.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Duration
import java.time.Instant

/**
 * The phone's photos and videos, trashed and unfinished ones left out. Each flow reads off the main thread,
 * emits again when MediaStore changes, and fails (not an empty list) when MediaStore cannot be read.
 * A permission change emits nothing: collect again after one.
 */
public interface MediaSource {
    public fun access(): MediaAccess

    /**
     * MediaStore's version of the phone's own storage. When it differs from the one kept with stored ids or uris,
     * the database was rebuilt and they may name other files: drop them.
     */
    public suspend fun version(): String

    /** Buckets that hold something, the one with the newest item first. */
    public fun albums(): Flow<List<Album>>

    /** One album's items, newest first. Empty when the album is gone. */
    public fun items(albumId: String): Flow<List<MediaItem>>

    /** Every photo and video of at least [minBytes] bytes, largest first. */
    public fun largest(minBytes: Long): Flow<List<MediaFile>>
}

public fun MediaSource(context: Context): MediaSource = MediaStoreSource(context.applicationContext)

private class Row(
    val albumId: String,
    val albumName: String?,
    val item: MediaItem,
    val fileName: String?,
    val folder: String?,
)

private val newestFirst = compareByDescending<Row> { it.item.date }.thenByDescending { it.item.id }

private class MediaStoreSource(
    private val context: Context,
) : MediaSource {
    private val resolver: ContentResolver = context.contentResolver

    override fun access(): MediaAccess = mediaAccessOf(context)

    override suspend fun version(): String = withContext(Dispatchers.IO) { MediaStore.getVersion(context) }

    override fun albums(): Flow<List<Album>> =
        onChange {
            read(null)
                .groupBy { it.albumId }
                .map { (id, rows) ->
                    Album(id, rows.first().albumName, rows.size, rows.sumOf { it.item.bytes }, rows.first().item)
                }
        }

    override fun items(albumId: String): Flow<List<MediaItem>> = onChange { read(albumId).map { it.item } }

    override fun largest(minBytes: Long): Flow<List<MediaFile>> =
        onChange {
            read(null, minBytes)
                .sortedWith(compareByDescending<Row> { it.item.bytes }.thenByDescending { it.item.id })
                .map { MediaFile(it.item, it.fileName, it.folder) }
        }

    private fun <T> onChange(read: () -> T): Flow<T> =
        callbackFlow {
            val observer =
                object : ContentObserver(null) {
                    override fun onChange(selfChange: Boolean) {
                        trySend(Unit)
                    }
                }
            // Registered before the first read, so a change during it is not lost.
            resolver.registerContentObserver(Uri.parse("content://${MediaStore.AUTHORITY}"), true, observer)
            trySend(Unit)
            awaitClose { resolver.unregisterContentObserver(observer) }
        }.conflate()
            .map { read() }
            .flowOn(Dispatchers.IO)
            .distinctUntilChanged()

    private fun read(
        albumId: String?,
        minBytes: Long = 0,
    ): List<Row> {
        var selection = "${FileColumns.MEDIA_TYPE} IN (${FileColumns.MEDIA_TYPE_IMAGE},${FileColumns.MEDIA_TYPE_VIDEO})"
        var args: Array<String>? = null
        if (albumId == "") {
            selection += " AND ${FileColumns.BUCKET_ID} IS NULL"
        } else if (albumId != null) {
            selection += " AND ${FileColumns.BUCKET_ID} = ?"
            args = arrayOf(albumId)
        }
        // A number, so it can be part of the selection.
        if (minBytes > 0) selection += " AND ${FileColumns.SIZE} >= $minBytes"
        val cursor =
            resolver.query(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), PROJECTION, selection, args, null)
                ?: throw IOException("MediaStore did not answer")
        return cursor.use { rows(it) }.sortedWith(newestFirst)
    }

    private fun rows(cursor: Cursor): List<Row> {
        val id = cursor.getColumnIndexOrThrow(FileColumns._ID)
        val type = cursor.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
        val volume = cursor.getColumnIndexOrThrow(FileColumns.VOLUME_NAME)
        val bucket = cursor.getColumnIndexOrThrow(FileColumns.BUCKET_ID)
        val name = cursor.getColumnIndexOrThrow(FileColumns.BUCKET_DISPLAY_NAME)
        val size = cursor.getColumnIndexOrThrow(FileColumns.SIZE)
        val taken = cursor.getColumnIndexOrThrow(FileColumns.DATE_TAKEN)
        val modified = cursor.getColumnIndexOrThrow(FileColumns.DATE_MODIFIED)
        val duration = cursor.getColumnIndexOrThrow(FileColumns.DURATION)
        val fileName = cursor.getColumnIndexOrThrow(FileColumns.DISPLAY_NAME)
        val folder = cursor.getColumnIndexOrThrow(FileColumns.RELATIVE_PATH)
        val rows = ArrayList<Row>(cursor.count)
        while (cursor.moveToNext()) {
            val video = cursor.getInt(type) == FileColumns.MEDIA_TYPE_VIDEO
            val volumeName = cursor.getString(volume) ?: MediaStore.VOLUME_EXTERNAL
            val collection =
                if (video) MediaStore.Video.Media.getContentUri(volumeName) else MediaStore.Images.Media.getContentUri(volumeName)
            val takenMillis = cursor.getLong(taken)
            val item =
                MediaItem(
                    id = cursor.getLong(id),
                    uri = ContentUris.withAppendedId(collection, cursor.getLong(id)),
                    type = if (video) MediaType.Video else MediaType.Image,
                    bytes = cursor.getLong(size).coerceAtLeast(0),
                    date = if (takenMillis > 0) Instant.ofEpochMilli(takenMillis) else Instant.ofEpochSecond(cursor.getLong(modified)),
                    duration = if (video && !cursor.isNull(duration)) Duration.ofMillis(cursor.getLong(duration)) else null,
                )
            rows +=
                Row(cursor.getString(bucket).orEmpty(), cursor.getString(name), item, cursor.getString(fileName), cursor.getString(folder))
        }
        return rows
    }

    private companion object {
        val PROJECTION =
            arrayOf(
                FileColumns._ID,
                FileColumns.MEDIA_TYPE,
                FileColumns.VOLUME_NAME,
                FileColumns.BUCKET_ID,
                FileColumns.BUCKET_DISPLAY_NAME,
                FileColumns.SIZE,
                FileColumns.DATE_TAKEN,
                FileColumns.DATE_MODIFIED,
                FileColumns.DURATION,
                FileColumns.DISPLAY_NAME,
                FileColumns.RELATIVE_PATH,
            )
    }
}
