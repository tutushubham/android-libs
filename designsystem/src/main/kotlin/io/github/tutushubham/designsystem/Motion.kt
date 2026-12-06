package io.github.tutushubham.designsystem

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** True when the system animation scale is 0 ("Remove animations"); motion then drops to a short fade (A5). */
@Composable
public fun systemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

internal val LocalReducedMotion = staticCompositionLocalOf { false }

private const val REDUCED_MOTION_MILLIS = 100

/** Spring spec for size and position changes; a 100 ms fade when reduced motion is on. */
@Composable
public fun <T> dsSpatialSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) tween(REDUCED_MOTION_MILLIS) else MaterialTheme.motionScheme.defaultSpatialSpec()

/** Spring spec for colour and alpha changes; a 100 ms fade when reduced motion is on. */
@Composable
public fun <T> dsEffectsSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) tween(REDUCED_MOTION_MILLIS) else MaterialTheme.motionScheme.defaultEffectsSpec()
