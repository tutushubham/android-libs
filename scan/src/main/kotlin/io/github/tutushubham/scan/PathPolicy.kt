package io.github.tutushubham.scan

import java.nio.file.Paths

/** Why a path may or may not be deleted by a cleaner. */
public enum class DeleteVerdict { Allowed, OutsideStorage, StorageRoot, OtherAppData, UserMedia }

/**
 * The allow-list a cleaner checks before deleting anything it found itself. Only files in shared storage or in this
 * app's own private folders are allowed; never another app's private data, never the user's media. Shared storage is
 * case-insensitive, so names are compared ignoring case. A file the user picks to delete goes through the system's own
 * delete request instead. The verdict is for a file, or for a folder only when it is empty: a folder in shared
 * storage that holds media (`WhatsApp/Media`) is `Allowed` as a path, so check each file inside it.
 */
public class PathPolicy(
    private val ownPackage: String,
    private val storageRoots: List<String> = listOf("/storage/emulated/0", "/sdcard", "/storage/self/primary"),
) {
    public fun canDelete(path: String): DeleteVerdict {
        if (!path.startsWith("/") || '\u0000' in path) return DeleteVerdict.OutsideStorage
        // On Windows (JVM tests) Paths uses '\'; turning it into '/' can only add segments, never skip a check.
        val normalized = runCatching { Paths.get(path).normalize().toString() }.getOrNull() ?: return DeleteVerdict.OutsideStorage
        val parts =
            normalized
                .replace('\\', '/')
                .split('/')
                .filter { it.isNotEmpty() }
        privateDataOwner(parts)?.let { owner ->
            return ownVerdict(owner, parts.size > ownerIndex(parts) + 1)
        }
        val root = storageRoots.map { r -> r.split('/').filter { it.isNotEmpty() } }.firstOrNull { startsWith(parts, it) }
        if (root == null) return DeleteVerdict.OutsideStorage
        val inside = parts.drop(root.size)
        if (inside.isEmpty()) return DeleteVerdict.StorageRoot
        val top = inside.first().lowercase()
        if (top == "android") {
            if (inside.size < 2 || inside[1].lowercase() !in APP_FOLDERS) return DeleteVerdict.OtherAppData
            val owner = inside.getOrNull(2) ?: return DeleteVerdict.OtherAppData
            return ownVerdict(owner, inside.size > 3)
        }
        if (top in MEDIA_FOLDERS) return DeleteVerdict.UserMedia
        if (inside.last().substringAfterLast('.', "").lowercase() in MEDIA_EXTENSIONS) return DeleteVerdict.UserMedia
        return DeleteVerdict.Allowed
    }

    private fun ownVerdict(
        owner: String,
        belowOwnFolder: Boolean,
    ) = when {
        owner != ownPackage -> DeleteVerdict.OtherAppData
        belowOwnFolder -> DeleteVerdict.Allowed
        else -> DeleteVerdict.StorageRoot
    }

    /** The package owning `/data/data/<pkg>` or `/data/user[_de]/<n>/<pkg>`, or null for any other path. */
    private fun privateDataOwner(parts: List<String>): String? {
        if (parts.firstOrNull() != "data") return null
        return when (parts.getOrNull(1)) {
            "data" -> parts.getOrElse(2) { "" }
            "user", "user_de" -> parts.getOrElse(3) { "" }
            else -> ""
        }
    }

    private fun ownerIndex(parts: List<String>) = if (parts[1] == "data") 2 else 3

    private fun startsWith(
        parts: List<String>,
        prefix: List<String>,
    ) = parts.size >= prefix.size && prefix.indices.all { parts[it].equals(prefix[it], ignoreCase = true) }

    private companion object {
        val APP_FOLDERS = setOf("data", "obb", "media")
        val MEDIA_FOLDERS =
            setOf("dcim", "pictures", "movies", "music", "podcasts", "ringtones", "alarms", "notifications", "audiobooks", "recordings")
        val MEDIA_EXTENSIONS =
            setOf(
                "jpg",
                "jpeg",
                "png",
                "gif",
                "webp",
                "heic",
                "heif",
                "bmp",
                "dng",
                "raw",
                "cr2",
                "cr3",
                "nef",
                "arw",
                "avif",
                "tif",
                "tiff",
                "mp4",
                "mkv",
                "mov",
                "3gp",
                "webm",
                "avi",
                "m4v",
                "mpg",
                "mpeg",
                "wmv",
                "mp3",
                "m4a",
                "m4b",
                "aac",
                "flac",
                "ogg",
                "opus",
                "wav",
                "amr",
            )
    }
}
