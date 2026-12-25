package io.github.tutushubham.designsystem

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** True when the system animation scale is 0 ("Remove animations"); movement then stops and fades are short (A5). Follows changes. */
@Composable
public fun systemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver

    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var reduced by remember(resolver) { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reduced = read()
                }
            }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        resolver.registerContentObserver(uri, false, observer)
        // It may have changed before the observer was registered.
        reduced = read()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

internal val LocalReducedMotion = staticCompositionLocalOf { false }

private const val REDUCED_MOTION_MILLIS = 100
private const val FILL_MILLIS = 900

/** Spring spec for size and position changes; they happen at once when reduced motion is on. */
@Composable
public fun <T> dsSpatialSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()

/** Spring spec for colour and alpha changes; a 100 ms fade when reduced motion is on. */
@Composable
public fun <T> dsEffectsSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) tween(REDUCED_MOTION_MILLIS) else MaterialTheme.motionScheme.defaultEffectsSpec()

/** For a gauge or chart filling once as it arrives; it is full at once when reduced motion is on. */
@Composable
public fun <T> dsFillSpec(): FiniteAnimationSpec<T> = if (LocalReducedMotion.current) snap() else tween(FILL_MILLIS)
