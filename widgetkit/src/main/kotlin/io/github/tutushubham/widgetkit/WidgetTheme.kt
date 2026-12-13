package io.github.tutushubham.widgetkit

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders

/** The colour schemes an app gives `DsTheme`, as Glance colours that follow the system's dark setting. */
public fun dsWidgetColors(
    light: ColorScheme,
    dark: ColorScheme,
): ColorProviders = ColorProviders(light = light, dark = dark)

/**
 * The widget counterpart of `DsTheme`. With [dynamicColor] on, the wallpaper colours are used and [light] and [dark]
 * are ignored; every supported Android version has them.
 */
@Composable
public fun DsWidgetTheme(
    light: ColorScheme,
    dark: ColorScheme,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (dynamicColor) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(colors = dsWidgetColors(light, dark), content = content)
    }
}
