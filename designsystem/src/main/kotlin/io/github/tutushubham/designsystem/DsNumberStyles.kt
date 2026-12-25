package io.github.tutushubham.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Light-weight styles with tabular figures for numbers that are read at a glance: [hero] is the one big number
 * of a screen, [large] a value that leads its own card
 * and [medium] a tile's value or a value beside other text.
 */
@Immutable
public data class DsNumberStyles(
    val hero: TextStyle,
    val large: TextStyle,
    val medium: TextStyle,
)

/** The number styles on the app's [typography], so its font applies. */
internal fun numberStyles(typography: Typography): DsNumberStyles {
    fun TextStyle.thin() = copy(fontWeight = FontWeight.Light).merge(DsTabularFigures)
    return DsNumberStyles(
        hero = typography.displayLarge.thin(),
        large = typography.displaySmall.thin(),
        medium = typography.headlineSmall.thin(),
    )
}
