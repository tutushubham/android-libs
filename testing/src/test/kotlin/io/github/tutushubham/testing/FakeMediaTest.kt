package io.github.tutushubham.testing

import android.content.Context
import io.github.tutushubham.media.ChunkStatus
import io.github.tutushubham.media.MediaType
import io.github.tutushubham.media.RemovalKind
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FakeMediaTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val recorded = MutableStateFlow(emptyList<HistoryEntry>())
    private val history =
        object : HistoryStore {
            override val entries = recorded

            override suspend fun add(entry: HistoryEntry) {
                recorded.value += entry
            }

            override suspend fun clear() {
                entries.value = emptyList()
            }
        }
    private val safety = Safety({ false }, history)
    private val keep = testMediaItem(1)
    private val stuck = testMediaItem(2)
    private val toss = testMediaItem(3, bytes = 500)
    private val source = FakeMediaSource(mapOf("Camera" to listOf(keep, stuck, toss)))
    private val remover = FakeMediaRemover(context, source)

    private fun confirmation(vararg uris: String) = safety.preview(FeatureId("clean"), uris.toList()).confirm()!!

    @Test
    fun theFakeListsTheLargestAsTheRealSourceDoes() {
        val source = FakeMediaSource(mapOf("Camera" to listOf(testMediaItem(1, bytes = 10), testMediaItem(2, MediaType.Video, bytes = 30))))

        val files = runBlocking { source.largest(11).first() }

        assertEquals(listOf("2.mp4"), files.map { it.name })
        assertEquals("Camera/", files.single().folder)
    }

    @Test
    fun albumsSumTheirItemsNewestAsCover() =
        runBlocking {
            val album = source.albums().first().single()

            assertEquals(listOf(3, 2_500L, toss), listOf(album.count, album.bytes, album.cover))
            assertEquals(listOf(toss, stuck, keep), source.items("Camera").first())
        }

    @Test
    fun removalTakesApprovedItemsOutAndKeepsFailingOnes() =
        runBlocking {
            remover.failing = setOf(stuck.uri)
            val confirmation = confirmation(toss.uri.toString(), stuck.uri.toString())

            val outcome = remover.remove(safety, confirmation, RemovalKind.Trash) { true }!!

            assertEquals(listOf(toss.uri), outcome.removed)
            assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
            assertEquals(listOf(stuck, keep), source.items("Camera").first())
            assertEquals(
                ActionStatus.Partial,
                recorded.value
                    .single()
                    .result.status,
            )
            assertNull(remover.remove(safety, confirmation, RemovalKind.Trash) { true })
        }

    @Test
    fun cancelLeavesEverything() =
        runBlocking {
            val outcome = remover.remove(safety, confirmation(toss.uri.toString()), RemovalKind.Delete) { false }!!

            assertEquals(ChunkStatus.Cancelled, outcome.chunks.single().status)
            assertEquals(3, source.items("Camera").first().size)
        }

    @Test
    fun aThrowingConfirmFailsAndStops() =
        runBlocking {
            val outcome = remover.remove(safety, confirmation(toss.uri.toString()), RemovalKind.Trash) { error("no activity") }!!

            assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
            assertEquals(3, source.items("Camera").first().size)
        }

    @Test
    fun aliasesAreOneItemAndOtherKeysAreRejected() =
        runBlocking {
            val alias = "content://media/external/images/media/3"
            val internal = "content://media/internal/images/media/1"

            val outcome = remover.remove(safety, confirmation(toss.uri.toString(), alias, internal), RemovalKind.Trash) { true }!!

            assertEquals(listOf(toss.uri), outcome.removed)
            assertEquals(listOf(internal), outcome.rejected)
            assertEquals(2, outcome.requested)
        }

    @Test
    fun unverifiedItemsAndACancelledCallerAreUnknown() =
        runBlocking {
            remover.unverified = setOf(toss.uri)
            val outcome = remover.remove(safety, confirmation(toss.uri.toString()), RemovalKind.Delete) { true }!!

            assertEquals(listOf(toss.uri), outcome.unknown)
            assertEquals(
                ActionStatus.Unverified,
                recorded.value
                    .last()
                    .result.status,
            )

            val failure =
                runCatching {
                    remover.remove(safety, confirmation(keep.uri.toString()), RemovalKind.Delete) {
                        throw CancellationException("gone")
                    }
                }.exceptionOrNull()

            assertEquals("gone", failure?.message)
            assertEquals(
                ActionStatus.Unverified,
                recorded.value
                    .last()
                    .result.status,
            )
        }
}
