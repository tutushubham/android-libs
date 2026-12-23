package io.github.tutushubham.media

import android.net.Uri
import java.time.Duration
import java.time.Instant

public enum class MediaType { Image, Video }

/**
 * One photo or video. [uri] is the MediaStore item; its text form is the key to preview for removal.
 * [date] is when it was taken, or else when the file last changed. [duration] is for videos only.
 */
public data class MediaItem(
    public val id: Long,
    public val uri: Uri,
    public val type: MediaType,
    public val bytes: Long,
    public val date: Instant,
    public val duration: Duration?,
)

/**
 * A [MediaItem] with its file name and the folder that holds it, relative to its volume (`Download/`).
 * Either is null when the phone gives none.
 */
public data class MediaFile(
    public val item: MediaItem,
    public val name: String?,
    public val folder: String?,
)

/**
 * A MediaStore bucket (a folder). [name] is null when the phone gives the folder none: the app supplies the text.
 * [cover] is the newest item.
 */
public data class Album(
    public val id: String,
    public val name: String?,
    public val count: Int,
    public val bytes: Long,
    public val cover: MediaItem,
)
