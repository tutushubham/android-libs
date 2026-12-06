package io.github.tutushubham.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The 4dp spacing grid. [touchTarget] is the minimum size of anything tappable (A1). */
@Immutable
public data class DsSpacing(
    val xs: Dp = 4.dp,
    val s: Dp = 8.dp,
    val m: Dp = 16.dp,
    val l: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val touchTarget: Dp = 48.dp,
)

internal val LocalDsSpacing = staticCompositionLocalOf { DsSpacing() }
