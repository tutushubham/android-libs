package io.github.tutushubham.settings

import android.content.Context
import android.provider.Settings.System
import android.util.Log
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.haptics.Haptics
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.prefs.ThemeMode
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * A group of rows the app adds to the settings screen under its own heading, usually [SettingsRow]s. The
 * library has no words for these groups, so a build without one has none of its text.
 */
public class SettingsSection(
    public val title: String,
    public val content: @Composable () -> Unit,
)

/** Whether the app should draw dark, given the stored choice. */
@Composable
public fun ThemeMode.isDark(): Boolean =
    when (this) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

/**
 * The settings screen: theme, haptics and sound stored through [repository], the app's own sections, then Help
 * and About. With [wallpaperColors], Appearance also has the "Use wallpaper colors" switch: pass true only in
 * an app that gives the stored choice to `DsTheme(dynamicColor = ...)`. In order: Appearance, Feedback, [access], [privacy] (the privacy-options entry, such as ad
 * choices), [data], Info. A null section is absent. The app draws the top bar, applies the theme (see [isDark])
 * and navigates; on wide screens its navigation can show the opened screen beside this one.
 *
 * A change that cannot be written leaves the control as it was.
 */
@Composable
public fun SettingsScreen(
    repository: SettingsRepository,
    onHelp: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
    access: SettingsSection? = null,
    privacy: SettingsSection? = null,
    data: SettingsSection? = null,
    wallpaperColors: Boolean = false,
) {
    val settings by remember(repository) { repository.settings }.collectAsState(initial = null)
    // Nothing until the stored values arrive, so a switch never shows a value that is not the user's.
    val stored = settings ?: return
    val current by rememberUpdatedState(stored)
    val view = LocalView.current
    val haptics = remember(view) { Haptics(view) { current } }
    val scope = rememberCoroutineScope()

    fun save(write: suspend SettingsRepository.() -> Unit) {
        scope.launch {
            try {
                repository.write()
            } catch (e: IOException) {
                Log.w("Settings", "Setting not saved", e)
            }
        }
    }

    ScreenColumn(modifier) {
        SectionHeader(stringResource(R.string.factory_settings_appearance))
        ThemeRow(stored.themeMode) { save { setThemeMode(it) } }
        if (wallpaperColors) {
            SwitchRow(
                title = stringResource(R.string.factory_settings_wallpaper_colors),
                supporting = null,
                checked = stored.wallpaperColors,
            ) { on ->
                haptics.perform(if (on) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                save { setWallpaperColors(on) }
            }
        }
        SectionHeader(stringResource(R.string.factory_settings_feedback))
        SwitchRow(
            title = stringResource(R.string.factory_settings_haptics),
            supporting = stringResource(R.string.factory_settings_haptics_note),
            checked = stored.haptics,
        ) { on ->
            // Felt with the value being chosen: turning haptics on is felt, turning them off is not.
            Haptics(view) { Settings(haptics = on) }.perform(HapticEvent.ToggleOn)
            save { setHaptics(on) }
        }
        SwitchRow(
            title = stringResource(R.string.factory_settings_sound),
            supporting =
                if (stored.sound && systemSoundsOff()) stringResource(R.string.factory_settings_sound_off_in_system) else null,
            checked = stored.sound,
        ) { on ->
            haptics.perform(if (on) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
            save { setSound(on) }
        }
        listOfNotNull(access, privacy, data).forEach {
            SectionHeader(it.title)
            it.content()
        }
        SectionHeader(stringResource(R.string.factory_settings_info))
        SettingsRow(stringResource(R.string.factory_settings_help), onHelp)
        SettingsRow(stringResource(R.string.factory_settings_about), onAbout)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    supporting: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    RowBody(title, supporting, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** The system's touch sounds setting, read again on every resume. */
@Composable
private fun systemSoundsOff(): Boolean {
    val context = LocalContext.current
    var off by remember { mutableStateOf(touchSoundsOff(context)) }
    LifecycleResumeEffect(context) {
        off = touchSoundsOff(context)
        onPauseOrDispose {}
    }
    return off
}

private fun touchSoundsOff(context: Context): Boolean = System.getInt(context.contentResolver, System.SOUND_EFFECTS_ENABLED, 1) == 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.factory_settings_theme)
    SettingsRow(title, onClick = { open = true }, supporting = themeName(selected))
    if (!open) return
    ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).selectableGroup()) {
            SectionHeader(title)
            ThemeMode.entries.forEach { mode ->
                val choose =
                    Modifier.selectable(selected = mode == selected, role = Role.RadioButton) {
                        open = false
                        onSelect(mode)
                    }
                RowBody(themeName(mode), supporting = null, modifier = choose) {
                    RadioButton(selected = mode == selected, onClick = null)
                }
            }
        }
    }
}

@Composable
private fun themeName(mode: ThemeMode): String =
    stringResource(
        when (mode) {
            ThemeMode.System -> R.string.factory_settings_theme_system
            ThemeMode.Light -> R.string.factory_settings_theme_light
            ThemeMode.Dark -> R.string.factory_settings_theme_dark
        },
    )
