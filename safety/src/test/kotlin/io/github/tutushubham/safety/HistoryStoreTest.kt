package io.github.tutushubham.safety

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant

private val NOW = Instant.parse("2026-12-14T10:00:00Z")

// Robolectric sets an Android version, without which DataStore cannot replace its file on Windows.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HistoryStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "history.preferences_pb") }
    private var now = NOW

    /** Opens the file, runs [block] and closes it again, as a process restart would. */
    private fun <T> open(block: suspend (HistoryStore, DataStore<Preferences>) -> T): T =
        runBlocking {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val store = PreferenceDataStoreFactory.create(scope = scope) { file }
            try {
                block(DataStoreHistoryStore(store) { now }, store)
            } finally {
                scope.cancel()
                scope.coroutineContext.job.join()
            }
        }

    private fun entry(
        at: Instant = NOW,
        count: Int = 1,
        feature: String = "junk",
        measured: Measurement<Long>? = null,
    ) = HistoryEntry(FeatureId(feature), at, ActionResult(ActionStatus.Partial, count, measured))

    @Test
    fun `after a read error the log is read again`() {
        open { history, store ->
            history.add(entry())
            var reads = 0
            val failingOnce =
                object : DataStore<Preferences> by store {
                    override val data = flow { if (reads++ == 0) throw IOException("disk") else emitAll(store.data) }
                }
            val seen = withTimeout(5_000) { DataStoreHistoryStore(failingOnce) { now }.entries.take(2).toList() }

            assertEquals(listOf(emptyList(), listOf(entry())), seen)
        }
    }

    @Test
    fun `entries survive a restart, newest first, with every field`() {
        val older = entry(NOW.minusSeconds(60), count = 3)
        val newer = entry(feature = "a|b\nc", measured = Measurement(-5L, Source.Estimate, NOW.minusMillis(7)))

        open { history, _ ->
            history.add(older)
            history.add(newer)
        }

        assertEquals(listOf(newer, older), open { history, _ -> history.entries.first() })
    }

    @Test
    fun `an entry written late still sorts by its time`() {
        val kept =
            open { history, _ ->
                history.add(entry(count = 2))
                history.add(entry(NOW.minusSeconds(60), count = 1))
                history.entries.first()
            }

        assertEquals(listOf(2, 1), kept.map { it.result.count })
    }

    @Test
    fun `the store on the device keeps one log for every caller`() =
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            now = Instant.now()

            HistoryStore(context).add(entry(now, count = 9))

            assertEquals(listOf(9), HistoryStore(context).entries.first().map { it.result.count })
        }

    @Test
    fun `only the newest 200 entries are kept`() {
        val kept =
            open { history, _ ->
                repeat(201) { history.add(entry(NOW.minusSeconds(1_000L - it), count = it)) }
                history.entries.first()
            }

        assertEquals((200 downTo 1).toList(), kept.map { it.result.count })
    }

    @Test
    fun `entries older than 90 days are not shown and are removed on the next write`() {
        val limit = NOW.minus(Duration.ofDays(90))
        open { history, _ ->
            history.add(entry(limit, count = 1))
            history.add(entry(limit.minusMillis(1), count = 2))

            assertEquals(listOf(1), history.entries.first().map { it.result.count })
        }

        now = NOW.plusMillis(1)

        open { history, store ->
            assertEquals(emptyList<HistoryEntry>(), history.entries.first())
            history.add(entry(now, count = 3))
            assertEquals(
                1,
                store.data
                    .first()
                    .asMap()
                    .values
                    .single()
                    .toString()
                    .lines()
                    .size,
            )
        }
    }

    @Test
    fun `a damaged line is skipped, not fatal`() {
        open { history, store ->
            history.add(entry(count = 4))
            store.edit { it[stringPreferencesKey("entries")] = "rubbish\n" + it[stringPreferencesKey("entries")] + "\n1|x|y" }

            assertEquals(listOf(4), history.entries.first().map { it.result.count })
        }
    }

    @Test
    fun `clear empties the log, is still empty after a restart and leaves other values alone`() {
        val other = stringPreferencesKey("other")
        open { history, store ->
            history.add(entry())
            store.edit { it[other] = "kept" }

            history.clear()

            assertEquals(emptyList<HistoryEntry>(), history.entries.first())
        }

        open { history, store ->
            assertEquals(emptyList<HistoryEntry>(), history.entries.first())
            assertEquals("kept", store.data.first()[other])
        }
    }

    @Test
    fun `an entry recorded after a clear is kept and clearing an empty log is harmless`() {
        val kept =
            open { history, _ ->
                history.clear()
                history.add(entry(count = 1))
                history.clear()
                history.add(entry(count = 2))
                history.entries.first()
            }

        assertEquals(listOf(2), kept.map { it.result.count })
    }

    @Test
    fun `entries recorded while a clear runs never bring cleared ones back`() {
        val kept =
            open { history, _ ->
                repeat(20) { history.add(entry(count = 100 + it)) }
                coroutineScope {
                    launch { history.clear() }
                    repeat(20) { launch { history.add(entry(count = it)) } }
                }
                history.entries.first()
            }

        // The clear was launched first: every old entry is gone and every new one is there.
        assertEquals((0 until 20).toList(), kept.map { it.result.count }.sorted())
    }
}
