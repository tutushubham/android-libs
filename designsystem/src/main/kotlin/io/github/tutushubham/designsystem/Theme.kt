package io.github.tutushubham.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Wraps [MaterialTheme] with the design-system tokens.
 *
 * The app passes its brand [colorScheme] (already light or dark); [darkTheme] picks the status roles and the
 * wallpaper scheme. With [dynamicColor] on, the wallpaper scheme replaces [colorScheme].
 *
 * [gradient] is the app's [ScreenBackground] pair. Without one, or with wallpaper colours, it is made from the
 * scheme in use by [dsGradient].
 */
@Composable
public fun DsTheme(
    colorScheme: ColorScheme,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    typography: Typography = DsTypography,
    shapes: Shapes = DsShapes,
    statusColors: StatusColors = if (darkTheme) DarkStatusColors else LightStatusColors,
    spacing: DsSpacing = DsSpacing(),
    reducedMotion: Boolean = systemReducedMotion(),
    gradient: DsGradient? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme =
        if (dynamicColor) {
            remember(context, darkTheme) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
        } else {
            colorScheme
        }
    CompositionLocalProvider(
        LocalStatusColors provides statusColors,
        LocalDsSpacing provides spacing,
        LocalReducedMotion provides reducedMotion,
        LocalDsGradient provides if (dynamicColor) dsGradient(scheme) else gradient ?: dsGradient(scheme),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}

/** Reads the tokens [DsTheme] provides. */
public object DsTokens {
    public val status: StatusColors
        @Composable @ReadOnlyComposable
        get() = LocalStatusColors.current

    public val spacing: DsSpacing
        @Composable @ReadOnlyComposable
        get() = LocalDsSpacing.current

    public val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current

    /** The [ScreenBackground] colours; outside [DsTheme], made from the Material scheme. */
    public val gradient: DsGradient
        @Composable @ReadOnlyComposable
        get() = LocalDsGradient.current ?: dsGradient(MaterialTheme.colorScheme)

    public val numbers: DsNumberStyles
        @Composable @ReadOnlyComposable
        get() = numberStyles(MaterialTheme.typography)
}
