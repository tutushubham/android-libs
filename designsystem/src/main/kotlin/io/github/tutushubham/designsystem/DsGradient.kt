package io.github.tutushubham.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** The two colours of [ScreenBackground]: a glow of [top] at the top centre fading to [bottom]. */
@Immutable
public data class DsGradient(
    val top: Color,
    val bottom: Color,
)

private const val DARK_TINT = 0.18f
private const val LIGHT_TINT = 0.12f

/** A gradient made from [scheme] itself: the background, tinted with the primary colour at the top. */
public fun dsGradient(scheme: ColorScheme): DsGradient {
    val tint = if (scheme.background.luminance() < 0.5f) DARK_TINT else LIGHT_TINT
    return DsGradient(top = lerp(scheme.background, scheme.primary, tint), bottom = scheme.background)
}

internal val LocalDsGradient = staticCompositionLocalOf<DsGradient?> { null }
