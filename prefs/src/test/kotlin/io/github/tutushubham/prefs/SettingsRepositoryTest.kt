package io.github.tutushubham.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

// Robolectric sets an Android version, without which DataStore cannot replace its file on Windows.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    /** Opens the file, runs [block] and closes it again, as a process restart would. */
    private fun <T> open(block: suspend (SettingsRepository) -> T): T =
        runBlocking {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val store =
                PreferenceDataStoreFactory.create(
                    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                    scope = scope,
                ) { file }
            try {
                block(DataStoreSettingsRepository(store))
            } finally {
                scope.cancel()
                scope.coroutineContext.job.join()
            }
        }

    @Test
    fun aFreshInstallHasTheDefaults() {
        assertEquals(Settings(), open { it.settings.first() })
    }

    @Test
    fun everyValueSurvivesAReopen() {
        open {
            it.setThemeMode(ThemeMode.Dark)
            it.setHaptics(false)
            it.setSound(true)
            it.setOnboardingDone(true)
            it.setAdsConsentShown(true)
            it.setWallpaperColors(true)
        }
        val expected =
            Settings(
                ThemeMode.Dark,
                haptics = false,
                sound = true,
                onboardingDone = true,
                adsConsentShown = true,
                wallpaperColors = true,
            )
        assertEquals(expected, open { it.settings.first() })
    }

    @Test
    fun aReadErrorShowsTheDefaultsAndThenTheStoredSettings() {
        var reads = 0
        val failingOnce =
            object : DataStore<Preferences> {
                override val data =
                    flow<Preferences> {
                        if (reads++ == 0) throw IOException("disk")
                        emit(preferencesOf(booleanPreferencesKey("sound") to true))
                    }

                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = error("not written")
            }

        val seen = runBlocking { withTimeout(5_000) { DataStoreSettingsRepository(failingOnce).settings.take(2).toList() } }

        assertEquals(listOf(Settings(), Settings(sound = true)), seen)
    }

    @Test
    fun aCorruptFileFallsBackToTheDefaults() {
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        assertEquals(Settings(), open { it.settings.first() })
    }
}
