package io.github.tutushubham.prefs

import kotlinx.coroutines.flow.Flow

/** Which colour theme the app uses. */
public enum class ThemeMode { System, Light, Dark }

/** The settings every app shares. A fresh install sees: haptics on, sound off, the app's own colours. */
public data class Settings(
    public val themeMode: ThemeMode = ThemeMode.System,
    public val haptics: Boolean = true,
    public val sound: Boolean = false,
    public val onboardingDone: Boolean = false,
    public val adsConsentShown: Boolean = false,
    public val wallpaperColors: Boolean = false,
)

/**
 * Reads and writes [Settings]. The stored repository's setters throw [java.io.IOException] when the
 * file cannot be written; catch it where the user changes a setting.
 */
public interface SettingsRepository {
    /** The current settings, then every change. */
    public val settings: Flow<Settings>

    public suspend fun setThemeMode(mode: ThemeMode)

    public suspend fun setHaptics(enabled: Boolean)

    public suspend fun setSound(enabled: Boolean)

    /** Whether colours come from the wallpaper in place of the app's own. */
    public suspend fun setWallpaperColors(enabled: Boolean)

    public suspend fun setOnboardingDone(done: Boolean)

    public suspend fun setAdsConsentShown(shown: Boolean)
}
