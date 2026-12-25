package io.github.tutushubham.scan

import io.github.tutushubham.scan.DeleteVerdict.Allowed
import io.github.tutushubham.scan.DeleteVerdict.OtherAppData
import io.github.tutushubham.scan.DeleteVerdict.OutsideStorage
import io.github.tutushubham.scan.DeleteVerdict.StorageRoot
import io.github.tutushubham.scan.DeleteVerdict.UserMedia
import org.junit.Assert.assertEquals
import org.junit.Test

class PathPolicyTest {
    private val policy = PathPolicy(ownPackage = "com.own")

    private fun check(vararg cases: Pair<String, DeleteVerdict>) =
        cases.forEach { (path, verdict) -> assertEquals(path, verdict, policy.canDelete(path)) }

    @Test
    fun sharedStorageJunkIsAllowed() =
        check(
            "/storage/emulated/0/Download/setup.apk" to Allowed,
            "/sdcard/.thumbnails/x.tmp" to Allowed,
            "/storage/self/primary/logs/a.log" to Allowed,
        )

    @Test
    fun otherAppsPrivateDataIsNeverAllowed() =
        check(
            "/storage/emulated/0/Android/data/com.other/cache/a.tmp" to OtherAppData,
            "/storage/emulated/0/Android/obb/com.other/main.obb" to OtherAppData,
            "/storage/emulated/0/android/MEDIA/com.other/x.tmp" to OtherAppData,
            "/storage/emulated/0/Android/data" to OtherAppData,
            "/storage/emulated/0/Android" to OtherAppData,
            "/sdcard/Android/" to OtherAppData,
            "/storage/emulated/0/android/../Android" to OtherAppData,
            "/storage/emulated/0/Android/other/x.tmp" to OtherAppData,
            "/data/data/com.other/cache/a.tmp" to OtherAppData,
            "/data/user/0/com.other/files/a" to OtherAppData,
            "/data/user_de/0/com.other/a" to OtherAppData,
            "/data/app/com.other/base.apk" to OtherAppData,
        )

    @Test
    fun ownPrivateDataIsAllowedButNotItsRoot() =
        check(
            "/data/user/0/com.own/cache/a.tmp" to Allowed,
            "/data/data/com.own/files/x" to Allowed,
            "/storage/emulated/0/Android/data/com.own/cache/a.tmp" to Allowed,
            "/data/data/com.own" to StorageRoot,
            "/storage/emulated/0/Android/data/com.own" to StorageRoot,
        )

    @Test
    fun userMediaIsNeverAllowed() =
        check(
            "/storage/emulated/0/DCIM/Camera/IMG_1.jpg" to UserMedia,
            "/storage/emulated/0/dcim/x.tmp" to UserMedia,
            "/storage/emulated/0/Pictures/a.bin" to UserMedia,
            "/storage/emulated/0/Music/song.mp3" to UserMedia,
            "/storage/emulated/0/Recordings/a" to UserMedia,
            "/storage/emulated/0/Download/clip.MP4" to UserMedia,
            "/storage/emulated/0/Download/photo.heic" to UserMedia,
            "/storage/emulated/0/Download/photo.AVIF" to UserMedia,
            "/storage/emulated/0/Download/clip.m4v" to UserMedia,
            "/storage/emulated/0/Download/shot.nef" to UserMedia,
        )

    @Test
    fun rootsRelativeAndEscapingPathsAreRejected() =
        check(
            "/storage/emulated/0" to StorageRoot,
            "/sdcard/" to StorageRoot,
            "Download/a.tmp" to OutsideStorage,
            "/system/app/x.apk" to OutsideStorage,
            "/storage/emulated/0/../../../system/x" to OutsideStorage,
            "/storage/emulated/0/Download/../Android/data/com.other/a" to OtherAppData,
            "/storage/emulated/0/Download/../DCIM/a.tmp" to UserMedia,
            "/storage/emulated/0/Download/a\u0000.tmp" to OutsideStorage,
        )
}
