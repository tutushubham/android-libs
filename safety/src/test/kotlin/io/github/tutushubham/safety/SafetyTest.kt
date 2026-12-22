package io.github.tutushubham.safety

import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.time.Instant

private val FEATURE = FeatureId("stop-apps")
private val NOW = Instant.parse("2026-12-14T10:00:00Z")

private class RecordingHistory : HistoryStore {
    val added = MutableStateFlow(emptyList<HistoryEntry>())
    override val entries: Flow<List<HistoryEntry>> = added

    override suspend fun add(entry: HistoryEntry) {
        yield()
        added.value = added.value + entry
    }

    override suspend fun clear() {
        added.value = emptyList()
    }
}

class SafetyTest {
    private val history = RecordingHistory()
    private var blocked = setOf("launcher")
    private val safety = Safety(ProtectedList { it in blocked }, history) { NOW }

    private fun done(count: Int) = ActionResult(ActionStatus.Done, count)

    @Test
    fun `protected and blank keys are never offered`() {
        val preview = safety.preview(FEATURE, listOf("a", "launcher", "", "  ", "b", "a"))

        assertEquals(listOf("a", "b"), preview.keys)
    }

    @Test
    fun `nothing to act on cannot be confirmed`() {
        assertNull(safety.preview(FEATURE, emptyList()).confirm())
        assertNull(safety.preview(FEATURE, listOf("launcher")).confirm())
    }

    @Test
    fun `a second tap on the same preview gives no second confirmation`() {
        val preview = safety.preview(FEATURE, listOf("a"))

        assertNotNull(preview.confirm())
        assertNull(preview.confirm())
    }

    @Test
    fun `a protection check that throws at execution stops the action`() {
        var broken = false
        val safety = Safety(ProtectedList { check(!broken) { "unknown" }.let { false } }, history) { NOW }
        val confirmation = safety.preview(FEATURE, listOf("a")).confirm()!!
        broken = true

        assertThrows(IllegalStateException::class.java) {
            runBlocking { safety.execute(confirmation) { error("must not run") } }
        }

        assertEquals(emptyList<HistoryEntry>(), history.added.value)
    }

    @Test
    fun `the preview does not follow the caller's list`() {
        val chosen = mutableListOf("a")
        val preview = safety.preview(FEATURE, chosen)
        chosen += "launcher"

        assertEquals(listOf("a"), preview.keys)
    }

    @Test
    fun `execution records what, when and result once`() =
        runBlocking {
            val result = safety.execute(safety.preview(FEATURE, listOf("a", "b")).confirm()!!) { done(it.size) }

            assertEquals(done(2), result)
            assertEquals(listOf(HistoryEntry(FEATURE, NOW, done(2))), history.added.value)
        }

    @Test
    fun `one confirmation runs once, also when tapped twice at the same time`() =
        runBlocking {
            val confirmation = safety.preview(FEATURE, listOf("a")).confirm()!!
            var runs = 0

            val results =
                List(2) {
                    async {
                        safety.execute(confirmation) {
                            runs++
                            yield()
                            done(1)
                        }
                    }
                }.awaitAll()

            assertEquals(1, runs)
            assertEquals(listOf(done(1), null), results)
            assertEquals(1, history.added.value.size)
        }

    @Test
    fun `a key protected after the confirmation is left out`() =
        runBlocking {
            val confirmation = safety.preview(FEATURE, listOf("a", "b")).confirm()!!
            blocked = setOf("b")
            var seen = emptyList<String>()

            safety.execute(confirmation) {
                seen = it
                done(it.size)
            }

            assertEquals(listOf("a"), seen)
        }

    @Test
    fun `when everything became protected the action does not run`() =
        runBlocking {
            val confirmation = safety.preview(FEATURE, listOf("a")).confirm()!!
            blocked = setOf("a")

            val result = safety.execute(confirmation) { error("must not run") }

            assertEquals(ActionResult(ActionStatus.Cancelled, 0), result)
            assertEquals(1, history.added.value.size)
        }

    @Test
    fun `a failing action is recorded as interrupted and the error is passed on`() {
        val confirmation = safety.preview(FEATURE, listOf("a")).confirm()!!

        assertThrows(IOException::class.java) {
            runBlocking { safety.execute(confirmation) { throw IOException("gone") } }
        }

        assertEquals(listOf(ActionStatus.Interrupted), history.added.value.map { it.result.status })
    }

    @Test
    fun `a cancelled action is still recorded`() =
        runBlocking {
            val confirmation = safety.preview(FEATURE, listOf("a")).confirm()!!
            val started = CompletableDeferred<Unit>()
            val job =
                launch {
                    safety.execute(confirmation) {
                        started.complete(Unit)
                        awaitCancellation()
                    }
                }
            started.await()

            job.cancelAndJoin()

            assertEquals(listOf(ActionStatus.Cancelled), history.added.value.map { it.result.status })
        }

    @Test
    fun `a history write that fails does not hide the result of a finished action`() =
        runBlocking {
            val broken =
                object : HistoryStore {
                    override val entries: Flow<List<HistoryEntry>> = MutableStateFlow(emptyList())

                    override suspend fun add(entry: HistoryEntry) = throw IOException("full")

                    override suspend fun clear() = Unit
                }
            val safety = Safety(ProtectedList { false }, broken) { NOW }

            val result = safety.execute(safety.preview(FEATURE, listOf("a")).confirm()!!) { done(1) }

            assertEquals(done(1), result)
        }

    @Test(expected = CancellationException::class)
    fun `a protection check that throws stops the preview`() {
        Safety(ProtectedList { throw CancellationException("unknown") }, history) { NOW }.preview(FEATURE, listOf("a"))
    }
}
