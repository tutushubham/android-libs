package io.github.tutushubham.safety

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.Duration
import java.time.Instant

/** The local action log: the newest 200 entries of the last 90 days. */
public interface HistoryStore {
    /** Newest first. */
    public val entries: Flow<List<HistoryEntry>>

    public suspend fun add(entry: HistoryEntry)

    /** Deletes every entry of this log and nothing else. Call it only from the user's confirming tap. Throws if it cannot. */
    public suspend fun clear()
}

private val Context.historyFile: DataStore<Preferences> by preferencesDataStore(
    name = "factory_history",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** The [HistoryStore] stored on the device. Safe to call more than once: all share one file. */
public fun HistoryStore(context: Context): HistoryStore = DataStoreHistoryStore(context.applicationContext.historyFile)

private const val MAX_ENTRIES = 200
private const val RETRY_MILLIS = 1_000L
private val MAX_AGE = Duration.ofDays(90)
private val ENTRIES = stringPreferencesKey("entries")

internal class DataStoreHistoryStore(
    private val store: DataStore<Preferences>,
    private val clock: () -> Instant = Instant::now,
) : HistoryStore {
    // A read error shows an empty log and reads again, so later entries still arrive.
    override val entries: Flow<List<HistoryEntry>> =
        store.data
            .retryWhen { cause, _ ->
                if (cause !is IOException) return@retryWhen false
                emit(emptyPreferences())
                delay(RETRY_MILLIS)
                true
            }.map { retained(decode(it)) }

    override suspend fun add(entry: HistoryEntry) {
        store.edit { preferences ->
            preferences[ENTRIES] = retained(listOf(entry) + decode(preferences)).joinToString("\n", transform = ::encode)
        }
    }

    override suspend fun clear() {
        store.edit { it.remove(ENTRIES) }
    }

    private fun retained(entries: List<HistoryEntry>): List<HistoryEntry> {
        val oldest = clock().minus(MAX_AGE)
        return entries.filter { !it.timestamp.isBefore(oldest) }.sortedByDescending { it.timestamp }.take(MAX_ENTRIES)
    }

    private fun decode(preferences: Preferences) = preferences[ENTRIES].orEmpty().lines().mapNotNull(::decodeLine)

    private fun encode(entry: HistoryEntry): String {
        val measured = entry.result.measured
        return listOf(
            entry.timestamp.toEpochMilli(),
            entry.result.status.name,
            entry.result.count,
            measured?.value ?: "",
            measured?.source?.name ?: "",
            measured?.timestamp?.toEpochMilli() ?: "",
            URLEncoder.encode(entry.feature.value, "UTF-8"),
        ).joinToString("|")
    }

    // Null for a line this version cannot read.
    private fun decodeLine(line: String): HistoryEntry? =
        try {
            val (at, status, count, value, source) = line.split("|")
            val (measuredAt, feature) = line.split("|").drop(5)
            val measured =
                if (value.isEmpty()) {
                    null
                } else {
                    Measurement(value.toLong(), Source.valueOf(source), Instant.ofEpochMilli(measuredAt.toLong()))
                }
            HistoryEntry(
                FeatureId(URLDecoder.decode(feature, "UTF-8")),
                Instant.ofEpochMilli(at.toLong()),
                ActionResult(ActionStatus.valueOf(status), count.toInt(), measured),
            )
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
}
