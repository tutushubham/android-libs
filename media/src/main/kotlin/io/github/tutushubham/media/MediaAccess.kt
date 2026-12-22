package io.github.tutushubham.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** What the app may read now. The library declares no permission: the app declares and requests them. */
public enum class MediaAccess {
    /** Every photo and video. */
    Full,

    /** Only the items the user picked (Android 14 and later). Say so: albums and counts cover the selection only. */
    Selected,

    /** Every photo, but not every video. */
    ImagesOnly,

    /** Every video, but not every photo. */
    VideosOnly,

    /** No access: at most the app's own media is listed. */
    None,
}

internal fun mediaAccessOf(context: Context): MediaAccess {
    fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return if (granted(Manifest.permission.READ_EXTERNAL_STORAGE)) MediaAccess.Full else MediaAccess.None
    }
    val images = granted(Manifest.permission.READ_MEDIA_IMAGES)
    val videos = granted(Manifest.permission.READ_MEDIA_VIDEO)
    return when {
        images && videos -> MediaAccess.Full

        images -> MediaAccess.ImagesOnly

        videos -> MediaAccess.VideosOnly

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.Selected

        else -> MediaAccess.None
    }
}
