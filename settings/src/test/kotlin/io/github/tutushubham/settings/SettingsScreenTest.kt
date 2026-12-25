package io.github.tutushubham.settings

import android.content.Context
import android.provider.Settings.System
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.prefs.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException

private class MemoryRepository(
    initial: Settings = Settings(),
    private val failing: Boolean = false,
) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    private fun write(change: Settings.() -> Settings) {
        if (failing) throw IOException("disk full")
        settings.value = settings.value.change()
    }

    override suspend fun setThemeMode(mode: ThemeMode) = write { copy(themeMode = mode) }

    override suspend fun setHaptics(enabled: Boolean) = write { copy(haptics = enabled) }

    override suspend fun setSound(enabled: Boolean) = write { copy(sound = enabled) }

    override suspend fun setWallpaperColors(enabled: Boolean) = write { copy(wallpaperColors = enabled) }

    override suspend fun setOnboardingDone(done: Boolean) = write { copy(onboardingDone = done) }

    override suspend fun setAdsConsentShown(shown: Boolean) = write { copy(adsConsentShown = shown) }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp")
// Real text measurement, so the 200% font checks mean something.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun show(
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) { content() }
            }
        }
    }

    @Test
    fun themeHapticsAndSoundAreWrittenToTheSettingsFile() {
        val repository = SettingsRepository(context)
        show { SettingsScreen(repository, onHelp = {}, onAbout = {}) }
        // Nothing is drawn until the file has been read.
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Haptics")).fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithText("Haptics").assertIsOn().performClick()
        rule.onNodeWithText("Sound").assertIsOff().performClick()
        rule.onNodeWithText("Theme").performClick()
        rule.onNodeWithText("Dark").performClick()
        val chosen = Settings(themeMode = ThemeMode.Dark, haptics = false, sound = true)
        rule.waitUntil(5_000) { runBlocking { repository.settings.first() } == chosen }

        // DataStore shows a value just before its file is in place; a write that changes nothing waits for that. Copying
        // the file meanwhile can make Windows refuse to replace it.
        runBlocking { repository.setSound(true) }

        // What a restarted app would read: a new store over a copy of the file.
        val copy = File(context.cacheDir, "restart.preferences_pb")
        File(context.filesDir, "datastore/factory_settings.preferences_pb").copyTo(copy, overwrite = true)
        val scope = CoroutineScope(Dispatchers.IO + Job())
        val stored = runBlocking { PreferenceDataStoreFactory.create(scope = scope) { copy }.data.first() }
        scope.cancel()
        assertEquals("Dark", stored[stringPreferencesKey("theme_mode")])
        assertEquals(false, stored[booleanPreferencesKey("haptics")])
        assertEquals(true, stored[booleanPreferencesKey("sound")])
    }

    @Test
    fun storedValuesAreShownAndTheAppsSectionsSitBetweenFeedbackAndInfo() {
        var opened = ""
        show {
            SettingsScreen(
                MemoryRepository(Settings(themeMode = ThemeMode.Light, haptics = false, sound = true)),
                onHelp = { opened += "help " },
                onAbout = { opened += "about" },
                access = SettingsSection("Access") { SettingsRow("Permission manager", {}) },
                privacy = SettingsSection("Privacy and ads") { SettingsRow("Ad choices", {}) },
                data = SettingsSection("Data") { SettingsRow("History", {}) },
            )
        }

        rule.onNodeWithText("Light").assertExists()
        rule.onNodeWithText("Haptics").assertIsOff()
        rule.onNodeWithText("Sound").assertIsOn()
        val tops =
            listOf("Feedback", "Permission manager", "Ad choices", "History", "Info").map {
                rule
                    .onNodeWithText(it)
                    .getUnclippedBoundsInRoot()
                    .top.value
            }
        assertEquals(tops.sorted(), tops)
        rule.onNodeWithText("Ad choices").assertHasClickAction()
        rule.onNodeWithText("Help").performScrollTo().performClick()
        rule.onNodeWithText("About").performScrollTo().performClick()
        assertEquals("help about", opened)
    }

    @Test
    fun withoutSectionsThereIsNoPrivacyEntry() {
        show { SettingsScreen(MemoryRepository(), onHelp = {}, onAbout = {}) }

        rule.onNodeWithText("Privacy", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Access").assertDoesNotExist()
        rule.onNodeWithText("Use wallpaper colors").assertDoesNotExist()
    }

    @Test
    fun theWallpaperColorsSwitchIsOnlyThereWhenTheAppAsksAndStoresTheChoice() {
        val repository = MemoryRepository()
        var asked by mutableStateOf(false)
        show { SettingsScreen(repository, onHelp = {}, onAbout = {}, wallpaperColors = asked) }
        rule.onNodeWithText("Use wallpaper colors").assertDoesNotExist()

        asked = true
        rule.onNodeWithText("Use wallpaper colors").assertIsOff().performClick()
        rule.onNodeWithText("Use wallpaper colors").assertIsOn()
        assertTrue(repository.settings.value.wallpaperColors)
    }

    @Test
    fun aWriteThatFailsLeavesTheSwitchAsItWas() {
        show { SettingsScreen(MemoryRepository(failing = true), onHelp = {}, onAbout = {}) }

        rule.onNodeWithText("Haptics").performClick()
        rule.onNodeWithText("Haptics").assertIsOn()
    }

    @Test
    fun soundOnWithSystemTouchSoundsOffSaysNothingWillPlay() {
        System.putInt(context.contentResolver, System.SOUND_EFFECTS_ENABLED, 0)
        show { SettingsScreen(MemoryRepository(), onHelp = {}, onAbout = {}) }
        val note = "Your phone's touch sounds are off, so nothing will play"

        rule.onNodeWithText(note, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("Sound").performClick()
        rule.onNodeWithText(note, useUnmergedTree = true).assertExists()
    }

    @Test
    fun atDoubleFontOnASmallPhoneNoTextIsCutAndEveryRowCanBeReached() {
        System.putInt(context.contentResolver, System.SOUND_EFFECTS_ENABLED, 0)
        show(fontScale = 2f) { SettingsScreen(MemoryRepository(Settings(sound = true)), onHelp = {}, onAbout = {}) }
        val width = rule.onRoot().getUnclippedBoundsInRoot().right
        val texts =
            listOf(
                "Also follows your phone's touch feedback setting",
                "Your phone's touch sounds are off, so nothing will play",
                "Appearance",
                "About",
            )

        texts.forEach {
            val node = rule.onNodeWithText(it, useUnmergedTree = true)
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }

            val layout = layouts.single()
            // Every character is laid out. hasVisualOverflow is not reliable for a result read through semantics.
            assertFalse(it, layout.didOverflowHeight)
            assertEquals(it, it.length, layout.getLineEnd(layout.lineCount - 1))
            assertTrue(it, node.getUnclippedBoundsInRoot().right <= width)
        }
        rule.onNodeWithText("About").performScrollTo().assertIsDisplayed()
        assertTrue(
            rule
                .onNodeWithText("About")
                .getUnclippedBoundsInRoot()
                .height.value >= 48f,
        )
    }
}
