package io.github.tutushubham.media

import android.app.PendingIntent
import android.content.ClipData
import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.MediaStore
import org.robolectric.Robolectric

/** What the system dialog was asked for. */
class Request(
    val method: String,
    val uris: List<Uri>,
    val trashed: Int?,
) {
    val ids: List<Long> get() = uris.map { it.lastPathSegment!!.toLong() }
}

/**
 * Stands in for MediaProvider at the "media" authority: rows in SQLite, so the library's selections really run,
 * trashed rows hidden unless asked for, and the request calls that `MediaStore.create*Request` make.
 */
class FakeMediaProvider : ContentProvider() {
    private val db =
        SQLiteDatabase.create(null).apply {
            execSQL(
                "CREATE TABLE files (_id INTEGER PRIMARY KEY, media_type INTEGER, volume_name TEXT, bucket_id TEXT, " +
                    "bucket_display_name TEXT, _size INTEGER, datetaken INTEGER, date_modified INTEGER, duration INTEGER, " +
                    "is_trashed INTEGER, _display_name TEXT, relative_path TEXT)",
            )
        }
    val requests = mutableListOf<Request>()

    /** Queries answer null, as a dead provider does. */
    var dead = false

    var version = "v1"

    /** Ids this app is not allowed to see, as outside a photo selection. */
    var hidden = emptySet<Long>()

    /** Making a request throws. */
    var refuses = false

    fun add(
        id: Long,
        bucket: String? = "1",
        name: String? = "Camera",
        mediaType: Int = IMAGE,
        bytes: Long = 100,
        takenMillis: Long? = id * 1_000,
        modifiedSeconds: Long = id,
        duration: Long? = null,
        volume: String = "external_primary",
        trashed: Boolean = false,
        fileName: String? = "item$id",
        folder: String? = "DCIM/Camera/",
    ) {
        db.insertOrThrow(
            "files",
            null,
            ContentValues().apply {
                put("_id", id)
                put("media_type", mediaType)
                put("volume_name", volume)
                put("bucket_id", bucket)
                put("bucket_display_name", name)
                put("_size", bytes)
                put("datetaken", takenMillis)
                put("date_modified", modifiedSeconds)
                put("duration", duration)
                put("is_trashed", if (trashed) 1 else 0)
                put("_display_name", fileName)
                put("relative_path", folder)
            },
        )
    }

    fun erase(vararg ids: Long) {
        ids.forEach { db.delete("files", "_id = $it", null) }
        changed()
    }

    fun ids(trashed: Boolean = false): List<Long> =
        db.rawQuery("SELECT _id FROM files WHERE is_trashed = ${if (trashed) 1 else 0} ORDER BY _id", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }

    /** The user taps Allow on the newest request: it is carried out on all but [except]. */
    fun approve(except: Set<Long> = emptySet()): Boolean {
        val request = requests.last()
        request.ids.filter { it !in except }.forEach {
            if (request.method == "create_delete_request") {
                db.delete("files", "_id = $it", null)
            } else {
                db.execSQL("UPDATE files SET is_trashed = ${request.trashed} WHERE _id = $it")
            }
        }
        changed()
        return true
    }

    fun changed() = context!!.contentResolver.notifyChange(Uri.parse("content://media/external/images/media"), null)

    private fun select(
        projection: Array<String>?,
        selection: String?,
        args: Array<String>?,
        matchTrashed: Int,
    ): Cursor? {
        if (dead) return null
        val visible = if (matchTrashed == MediaStore.MATCH_INCLUDE) null else "is_trashed = 0"
        val allowed = if (hidden.isEmpty()) null else "_id NOT IN (${hidden.joinToString(",")})"
        val where = listOfNotNull(selection, visible, allowed).joinToString(" AND ") { "($it)" }
        return db.query("files", projection, where.ifEmpty { null }, args, null, null, null)
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        queryArgs: Bundle?,
        cancellationSignal: CancellationSignal?,
    ): Cursor? {
        check(uri == MediaStore.Files.getContentUri("external")) { "Unexpected query: $uri" }
        return select(
            projection,
            queryArgs?.getString(ContentResolver.QUERY_ARG_SQL_SELECTION),
            queryArgs?.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS),
            queryArgs?.getInt(MediaStore.QUERY_ARG_MATCH_TRASHED) ?: MediaStore.MATCH_DEFAULT,
        )
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? = select(projection, selection, selectionArgs, MediaStore.MATCH_DEFAULT)

    override fun call(
        method: String,
        arg: String?,
        extras: Bundle?,
    ): Bundle {
        if (method == "get_version") return Bundle().apply { putString(Intent.EXTRA_TEXT, version) }
        if (refuses) throw IllegalArgumentException("refused")
        @Suppress("DEPRECATION")
        val clip = extras!!.getParcelable<ClipData>("clip_data")!!

        @Suppress("DEPRECATION")
        val values = extras.getParcelable<ContentValues>("content_values")
        requests += Request(method, (0 until clip.itemCount).map { clip.getItemAt(it).uri }, values?.getAsInteger("is_trashed"))
        val intent = PendingIntent.getActivity(context!!, requests.size, Intent("dialog"), PendingIntent.FLAG_IMMUTABLE)
        return Bundle().apply { putParcelable("result", intent) }
    }

    override fun onCreate() = true

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = error("The library never writes")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Int = error("The library never writes")

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Int = error("The library never deletes by itself")

    companion object {
        const val IMAGE = 1
        const val VIDEO = 3

        fun install(): FakeMediaProvider = Robolectric.setupContentProvider(FakeMediaProvider::class.java, MediaStore.AUTHORITY)
    }
}

fun imageUri(id: Long): Uri = Uri.parse("content://media/external_primary/images/media/$id")

fun videoUri(id: Long): Uri = Uri.parse("content://media/external_primary/video/media/$id")
