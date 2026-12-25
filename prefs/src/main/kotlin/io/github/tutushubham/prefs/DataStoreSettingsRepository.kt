package io.github.tutushubham.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "factory_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** The [SettingsRepository] stored on the device. Safe to call more than once: all share one file. */
public fun SettingsRepository(context: Context): SettingsRepository = DataStoreSettingsRepository(context.applicationContext.settingsStore)

internal class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    // A read error shows the defaults and reads again, so later changes still arrive.
    override val settings: Flow<Settings> =
        store.data
            .retryWhen { cause, _ ->
                if (cause !is IOException) return@retryWhen false
                emit(emptyPreferences())
                delay(RETRY_MILLIS)
                true
            }.map { it.toSettings() }
            .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) = write(THEME, mode.name)

    override suspend fun setHaptics(enabled: Boolean) = write(HAPTICS, enabled)

    override suspend fun setSound(enabled: Boolean) = write(SOUND, enabled)

    override suspend fun setWallpaperColors(enabled: Boolean) = write(WALLPAPER, enabled)

    override suspend fun setOnboardingDone(done: Boolean) = write(ONBOARDING, done)

    override suspend fun setAdsConsentShown(shown: Boolean) = write(ADS_CONSENT, shown)

    private suspend fun <T> write(
        key: Preferences.Key<T>,
        value: T,
    ) {
        store.edit { it[key] = value }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == this[THEME] } ?: defaults.themeMode,
            haptics = this[HAPTICS] ?: defaults.haptics,
            sound = this[SOUND] ?: defaults.sound,
            onboardingDone = this[ONBOARDING] ?: defaults.onboardingDone,
            adsConsentShown = this[ADS_CONSENT] ?: defaults.adsConsentShown,
            wallpaperColors = this[WALLPAPER] ?: defaults.wallpaperColors,
        )
    }

    private companion object {
        const val RETRY_MILLIS = 1_000L
        val THEME = stringPreferencesKey("theme_mode")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUND = booleanPreferencesKey("sound")
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val ADS_CONSENT = booleanPreferencesKey("ads_consent_shown")
        val WALLPAPER = booleanPreferencesKey("wallpaper_colors")
    }
}
