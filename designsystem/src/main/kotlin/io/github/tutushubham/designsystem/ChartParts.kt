package io.github.tutushubham.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Above this font scale a gauge or bar chart is shown as rows (A4). */
internal const val ROWS_FONT_SCALE = 1.3f

/** A finite number that can be drawn; anything else is missing and draws nothing. */
internal fun Float?.drawable(): Float? = this?.takeIf { it.isFinite() && it >= 0f }

/** 0 to 1 once, as a chart arrives; it stays 1 across recreation and is 1 at once without animations. */
@Composable
internal fun arrivalProgress(spec: FiniteAnimationSpec<Float> = dsFillSpec()): Float {
    val reduced = DsTokens.reducedMotion
    var arrived by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (arrived || reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        arrived = true
        progress.animateTo(1f, spec)
    }
    return if (reduced) 1f else progress.value
}
