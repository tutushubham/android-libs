package io.github.tutushubham.media

import android.Manifest
import android.content.Context
import android.net.Uri
import io.github.tutushubham.media.FakeMediaProvider.Companion.VIDEO
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class MediaSourceTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val provider = FakeMediaProvider.install()
    private val source = MediaSource(context)

    private fun albums() = runBlocking { source.albums().first() }

    private fun items(albumId: String) = runBlocking { source.items(albumId).first() }

    @Test
    fun largestListsFilesFromTheGivenSizeUpWithNameAndFolder() {
        provider.add(1, bytes = 99)
        provider.add(2, bytes = 100, fileName = "a.jpg", folder = "Download/")
        provider.add(3, bytes = 900, mediaType = VIDEO, bucket = "8", fileName = null, folder = null)
        provider.add(4, bytes = 900, trashed = true)
        provider.add(5, bytes = 900, mediaType = 2) // audio
        provider.add(6, bytes = 100)

        val files = runBlocking { source.largest(100).first() }

        assertEquals(listOf(3L, 6L, 2L), files.map { it.item.id })
        assertNull(files[0].name)
        assertNull(files[0].folder)
        assertEquals("a.jpg", files[2].name)
        assertEquals("Download/", files[2].folder)
    }

    @Test
    fun albumsAreGroupedByBucketNewestFirst() {
        provider.add(1, bucket = "7", name = "Camera", bytes = 10)
        provider.add(2, bucket = "8", name = "Screenshots", bytes = 20)
        provider.add(3, bucket = "7", name = "Camera", bytes = 40, mediaType = VIDEO, duration = 1_500)
        provider.add(4, bucket = "9", name = "Camera", bytes = 80, trashed = true)
        provider.add(5, bucket = "7", name = "Camera", mediaType = 2) // audio

        val albums = albums()

        assertEquals(listOf("7", "8"), albums.map { it.id })
        assertEquals(listOf("Camera", "Screenshots"), albums.map { it.name })
        assertEquals(listOf(2, 1), albums.map { it.count })
        assertEquals(listOf(50L, 20L), albums.map { it.bytes })
        assertEquals(videoUri(3), albums[0].cover.uri)
    }

    @Test
    fun itemsCarryTypeUriSizeDateAndDuration() {
        provider.add(1, takenMillis = null, modifiedSeconds = 500, duration = 9)
        provider.add(2, takenMillis = 1_000, mediaType = VIDEO, duration = 1_500, volume = "1234-abcd")

        val (photo, video) = items("1")

        assertEquals(MediaItem(1, imageUri(1), MediaType.Image, 100, Instant.ofEpochSecond(500), null), photo)
        assertEquals("content://media/1234-abcd/video/media/2", video.uri.toString())
        assertEquals(MediaType.Video, video.type)
        assertEquals(Instant.ofEpochSecond(1), video.date)
        assertEquals(Duration.ofMillis(1_500), video.duration)
    }

    @Test
    fun aFolderWithoutBucketOrNameIsItsOwnAlbum() {
        provider.add(1, bucket = null, name = null)
        provider.add(2)

        val nameless = albums().single { it.id == "" }

        assertNull(nameless.name)
        assertEquals(listOf(1L), items("").map { it.id })
    }

    @Test
    fun anUnknownAlbumAndAnEmptyLibraryAreEmpty() {
        assertEquals(emptyList<Album>(), albums())
        provider.add(1)
        assertEquals(emptyList<MediaItem>(), items("404"))
        assertEquals(emptyList<MediaItem>(), items("1' OR '1'='1"))
    }

    @Test
    fun fiveThousandItemsAreAllListedInOrder() {
        (1L..5_000L).forEach { provider.add(it, bytes = 2) }

        val album = albums().single()

        assertEquals(5_000, album.count)
        assertEquals(10_000L, album.bytes)
        assertEquals((5_000L downTo 1L).toList(), items("1").map { it.id })
    }

    @Test
    fun aChangeInMediaStoreEmitsAgain() =
        runBlocking {
            provider.add(1)
            val seen = Channel<List<Int>>(Channel.UNLIMITED)
            val job = launch { source.albums().collect { albums -> seen.send(albums.map { it.count }) } }

            assertEquals(listOf(1), withTimeout(10_000) { seen.receive() })
            provider.add(2)
            provider.changed()
            val next = async(start = CoroutineStart.UNDISPATCHED) { seen.receive() }
            shadowOf(android.os.Looper.getMainLooper()).idle()
            assertEquals(listOf(2), withTimeout(10_000) { next.await() })
            job.cancel()
        }

    @Test
    fun stoppingCollectionUnregistersTheObserver() =
        runBlocking {
            val root = Uri.parse("content://media")
            val observers = shadowOf(context.contentResolver)
            val first = CompletableDeferred<Unit>()
            val job = launch { source.albums().collect { first.complete(Unit) } }
            withTimeout(10_000) { first.await() }
            assertEquals(1, observers.getContentObservers(root).size)

            job.cancelAndJoin()

            assertEquals(0, observers.getContentObservers(root).size)
        }

    @Test
    fun theVersionIsMediaStores() {
        assertEquals("v1", runBlocking { source.version() })
        provider.version = "v2"
        assertEquals("v2", runBlocking { source.version() })
    }

    @Test
    fun anUnreadableMediaStoreFailsInsteadOfLookingEmpty() {
        provider.dead = true

        assertThrows(IOException::class.java) { runBlocking { source.albums().take(1).toList() } }
    }

    @Test
    @Config(sdk = [34])
    fun accessTellsASelectionFromEverything() {
        fun grant(vararg permissions: String) = shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(*permissions)

        assertEquals(MediaAccess.None, source.access())
        grant(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        assertEquals(MediaAccess.Selected, source.access())
        grant(Manifest.permission.READ_MEDIA_IMAGES)
        assertEquals(MediaAccess.ImagesOnly, source.access())
        grant(Manifest.permission.READ_MEDIA_VIDEO)
        assertEquals(MediaAccess.Full, source.access())
    }

    @Test
    @Config(sdk = [34])
    fun videosAloneAreNotFullAccess() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.READ_MEDIA_VIDEO)

        assertEquals(MediaAccess.VideosOnly, source.access())
    }

    @Test
    @Config(sdk = [31])
    fun beforeAndroid13StorageReadIsTheAccess() {
        assertEquals(MediaAccess.None, source.access())
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.READ_EXTERNAL_STORAGE)
        assertEquals(MediaAccess.Full, source.access())
    }
}
