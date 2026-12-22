package io.github.tutushubham.media

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import io.github.tutushubham.media.FakeMediaProvider.Companion.VIDEO
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.safety.Confirmation
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private class RecordingHistory : HistoryStore {
    override val entries = MutableStateFlow(emptyList<HistoryEntry>())

    override suspend fun add(entry: HistoryEntry) {
        entries.value += entry
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class MediaRemoverTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val provider = FakeMediaProvider.install()
    private val remover = MediaRemover(context)
    private val history = RecordingHistory()
    private var protectedKeys = emptySet<String>()
    private val safety = Safety({ it in protectedKeys }, history)

    private fun add(ids: LongRange) = ids.forEach { provider.add(it) }

    private fun confirmation(uris: List<Uri>): Confirmation = keys(uris.map(Uri::toString))

    private fun keys(keys: List<String>): Confirmation = safety.preview(FeatureId("clean"), keys).confirm()!!

    private fun remove(
        uris: List<Uri>,
        kind: RemovalKind = RemovalKind.Trash,
        confirm: suspend (PendingIntent) -> Boolean = { provider.approve() },
    ) = runBlocking { remover.remove(safety, confirmation(uris), kind, confirm)!! }

    private val recorded get() =
        history.entries.value
            .single()
            .result

    private fun images(ids: LongRange) = ids.map(::imageUri)

    @Test
    fun trashAsksTheSystemAndReportsWhatMoved() {
        add(1L..2L)
        provider.add(3, mediaType = VIDEO)

        val outcome = remove(listOf(imageUri(1), videoUri(3)))

        val request = provider.requests.single()
        assertEquals("create_trash_request", request.method)
        assertEquals(1, request.trashed)
        assertEquals(listOf(imageUri(1), videoUri(3)), request.uris)
        assertEquals(listOf(imageUri(1), videoUri(3)), outcome.removed)
        assertEquals(ChunkStatus.Removed, outcome.chunks.single().status)
        assertEquals(200, outcome.removedBytes)
        assertEquals(2, outcome.requested)
        assertEquals(listOf(2L), provider.ids())
        assertEquals(listOf(1L, 3L), provider.ids(trashed = true))
        assertEquals(ActionStatus.Done, recorded.status)
        assertEquals(2, recorded.count)
        assertNull("trashing frees nothing yet", recorded.measured)
    }

    @Test
    fun deleteIsPermanentAndRecordsTheFreedBytes() {
        add(1L..3L)

        remove(images(1L..2L), RemovalKind.Delete)

        assertEquals("create_delete_request", provider.requests.single().method)
        assertEquals(listOf(3L), provider.ids())
        assertEquals(emptyList<Long>(), provider.ids(trashed = true))
        assertEquals(200L, recorded.measured?.value)
    }

    @Test
    fun requestsAreSplitAtThePlatformLimit() {
        add(1L..5_000L)

        val outcome = remove(images(1L..5_000L))

        assertEquals(listOf(2_000, 2_000, 1_000), provider.requests.map { it.uris.size })
        assertEquals(5_000, outcome.removed.size)
        assertEquals(emptyList<Long>(), provider.ids())
    }

    @Test
    fun exactlyTheLimitIsOneRequestAndOneMoreIsTwo() {
        add(1L..2_001L)

        remove(images(1L..2_000L))
        assertEquals(listOf(2_000), provider.requests.map { it.uris.size })

        provider.requests.clear()
        add(2_002L..4_001L)
        remove(images(2_001L..4_001L))
        assertEquals(listOf(2_000, 1), provider.requests.map { it.uris.size })
    }

    @Test
    fun cancelLeavesEverything() {
        add(1L..2_001L)

        val outcome = remove(images(1L..2_001L)) { false }

        assertEquals(1, provider.requests.size)
        assertEquals(listOf(ChunkStatus.Cancelled, ChunkStatus.Cancelled), outcome.chunks.map { it.status })
        assertEquals(emptyList<Uri>(), outcome.removed)
        assertEquals(2_001, outcome.requested)
        assertEquals(2_001, provider.ids().size)
        assertEquals(ActionStatus.Cancelled, recorded.status)
        assertEquals(0, recorded.count)
    }

    @Test
    fun cancellingALaterChunkKeepsWhatWasAlreadyRemoved() {
        add(1L..4_001L)

        val outcome = remove(images(1L..4_001L)) { if (provider.requests.size == 1) provider.approve() else false }

        assertEquals(2, provider.requests.size)
        assertEquals(
            listOf(ChunkStatus.Removed, ChunkStatus.Cancelled, ChunkStatus.Cancelled),
            outcome.chunks.map { it.status },
        )
        assertEquals(2_000, outcome.removed.size)
        assertEquals(2_001, provider.ids().size)
        assertEquals(ActionStatus.Partial, recorded.status)
        assertEquals(2_000, recorded.count)
    }

    @Test
    fun itemsGoneBeforeTheDialogAreLeftOutAndReported() {
        add(1L..3L)
        provider.add(4, trashed = true)
        val confirmation = confirmation(images(1L..4L) + videoUri(3))
        provider.erase(2)

        val outcome = runBlocking { remover.remove(safety, confirmation, RemovalKind.Trash) { provider.approve() }!! }

        assertEquals(listOf(1L, 3L), provider.requests.single().ids)
        assertEquals(images(1L..1L) + imageUri(3), outcome.removed)
        assertEquals(listOf(imageUri(2), imageUri(4)), outcome.missing)
        assertEquals(4, outcome.requested)
        assertEquals(ActionStatus.Partial, recorded.status)
    }

    @Test
    fun aUriOfTheWrongKindIsNotThatItem() {
        provider.add(1, mediaType = VIDEO)

        val outcome = remove(listOf(imageUri(1)))

        assertEquals(listOf(imageUri(1)), outcome.missing)
        assertEquals(emptyList<Request>(), provider.requests)
    }

    @Test
    fun whenEverythingIsGoneNoDialogIsShown() {
        val outcome = remove(images(1L..2L)) { error("no dialog") }

        assertEquals(images(1L..2L), outcome.missing)
        assertEquals(emptyList<Request>(), provider.requests)
        assertEquals(ActionStatus.Interrupted, recorded.status)
    }

    @Test
    fun anAlreadyTrashedItemCanStillBeDeleted() {
        provider.add(1, trashed = true)

        val outcome = remove(images(1L..1L), RemovalKind.Delete)

        assertEquals(images(1L..1L), outcome.removed)
        assertEquals(emptyList<Long>(), provider.ids(trashed = true))
    }

    @Test
    fun itemsStillThereAfterApprovalAreNotClaimed() {
        add(1L..3L)

        val outcome = remove(images(1L..3L), RemovalKind.Delete) { provider.approve(except = setOf(2)) }

        assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
        assertEquals(listOf(imageUri(1), imageUri(3)), outcome.removed)
        assertEquals(listOf(imageUri(2)), outcome.chunks.single().notRemoved)
        assertEquals(200, outcome.removedBytes)
        assertEquals(ActionStatus.Partial, recorded.status)
    }

    @Test
    fun aRequestThePlatformRefusesFailsAndRemovesNothing() {
        add(1L..1L)
        provider.refuses = true

        val outcome = remove(images(1L..1L)) { error("no dialog") }

        assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
        assertEquals(listOf(1L), provider.ids())
        assertEquals(ActionStatus.Interrupted, recorded.status)
    }

    @Test
    fun aDialogThatCannotBeLaunchedFailsItsChunk() {
        add(1L..1L)

        val outcome = remove(images(1L..1L)) { throw IllegalStateException("no activity") }

        assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
        assertEquals(images(1L..1L), outcome.chunks.single().notRemoved)
    }

    @Test
    fun anUnreadableMediaStoreAsksNothing() {
        add(1L..1L)
        provider.dead = true

        val outcome = remove(images(1L..1L)) { error("no dialog") }

        assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
        assertEquals(emptyList<Request>(), provider.requests)
    }

    @Test
    fun aResultThatCannotBeCheckedClaimsNothing() {
        add(1L..1L)

        val outcome =
            remove(images(1L..1L)) {
                provider.approve()
                provider.dead = true
                true
            }

        assertEquals(ChunkStatus.Failed, outcome.chunks.single().status)
        assertEquals(emptyList<Uri>(), outcome.removed)
    }

    @Test
    fun emptyInputCannotBeConfirmed() {
        assertNull(safety.preview(FeatureId("clean"), emptyList()).confirm())
        assertNull(safety.preview(FeatureId("clean"), listOf("", " ")).confirm())
    }

    @Test
    fun anythingButOneMediaItemIsNeverSent() {
        add(1L..2L)
        val bad =
            listOf(
                "content://media/external_primary/images/media", // the parent: every photo
                "content://media/external_primary/images/media/",
                "content://media/external_primary/images/media/1/thumbnail", // a child
                "content://media/external_primary/file/1",
                "content://media/external_primary/images/media/-1",
                "content://media/external_primary/images/media/99999999999999999999",
                "content://media/external_primary/images/media/1?deletedata=false",
                "content://10@media/external_primary/images/media/1",
                "content://downloads/external_primary/images/media/1",
                "file:///storage/emulated/0/DCIM/a.jpg",
                "/storage/emulated/0/DCIM/a.jpg",
                "1",
            )

        val outcome = runBlocking { remover.remove(safety, keys(bad), RemovalKind.Delete) { error("no dialog") }!! }

        assertEquals(bad, outcome.rejected)
        assertEquals(bad.size, outcome.requested)
        assertEquals(emptyList<Request>(), provider.requests)
        assertEquals(listOf(1L, 2L), provider.ids())
        assertEquals(ActionStatus.Interrupted, recorded.status)
    }

    @Test
    fun duplicateUrisAreAskedOnce() {
        add(1L..1L)
        val alias = Uri.parse("content://media/external/images/media/1")

        val outcome = remove(listOf(imageUri(1), imageUri(1), alias))

        assertEquals(listOf(imageUri(1)), provider.requests.single().uris)
        assertEquals(1, outcome.requested)
        assertEquals(ActionStatus.Done, recorded.status)
    }

    @Test
    fun aKeyProtectedAfterThePreviewIsNotTouched() {
        add(1L..1L)
        val confirmation = confirmation(images(1L..1L))
        protectedKeys = setOf(imageUri(1).toString())

        val outcome = runBlocking { remover.remove(safety, confirmation, RemovalKind.Delete) { error("no dialog") }!! }

        assertEquals(0, outcome.requested)
        assertEquals(listOf(1L), provider.ids())
    }

    @Test
    fun aConfirmationRunsOnce() {
        add(1L..1L)
        val confirmation = confirmation(images(1L..1L))

        runBlocking {
            remover.remove(safety, confirmation, RemovalKind.Trash) { false }
            assertNull(remover.remove(safety, confirmation, RemovalKind.Trash) { provider.approve() })
        }

        assertEquals(1, provider.requests.size)
        assertEquals(listOf(1L), provider.ids())
    }

    /** The screen goes away while the second dialog is up: the first chunk is still in the history. */
    @Test
    fun cancellingTheCallerRecordsWhatWasAlreadyRemoved() =
        runBlocking {
            add(1L..2_001L)
            val asked = CompletableDeferred<Unit>()
            var outcome: RemovalOutcome? = null
            val job =
                launch {
                    outcome =
                        remover.remove(safety, confirmation(images(1L..2_001L)), RemovalKind.Trash) {
                            if (provider.requests.size == 1) {
                                provider.approve()
                            } else {
                                asked.complete(Unit)
                                awaitCancellation()
                            }
                        }
                }
            withTimeout(30_000) { asked.await() }
            job.cancelAndJoin()

            assertNull("the cancellation is passed on", outcome)
            assertEquals(2_000, recorded.count)
            assertEquals(ActionStatus.Partial, recorded.status)
        }

    @Test
    fun anApprovalWhoseAnswerNeverArrivesIsStillCounted() =
        runBlocking {
            add(1L..1L)

            val failure =
                runCatching {
                    remover.remove(safety, confirmation(images(1L..1L)), RemovalKind.Delete) {
                        provider.approve()
                        throw CancellationException("screen gone")
                    }
                }.exceptionOrNull()

            assertEquals("screen gone", failure?.message)
            assertEquals(1, recorded.count)
        }
}
