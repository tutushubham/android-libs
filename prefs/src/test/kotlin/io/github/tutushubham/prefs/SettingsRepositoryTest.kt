package io.github.tutushubham.prefs

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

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
        }
        val expected = Settings(ThemeMode.Dark, haptics = false, sound = true, onboardingDone = true, adsConsentShown = true)
        assertEquals(expected, open { it.settings.first() })
    }

    @Test
    fun aCorruptFileFallsBackToTheDefaults() {
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        assertEquals(Settings(), open { it.settings.first() })
    }
}
