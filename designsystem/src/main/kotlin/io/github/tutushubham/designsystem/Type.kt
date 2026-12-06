package io.github.tutushubham.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/** Merge into a style so live values do not jitter as digits change. */
public val DsTabularFigures: TextStyle = TextStyle(fontFeatureSettings = "tnum")

private val base = Typography()

/**
 * The Material 3 scale on the system font, with `titleMedium` and `headlineSmall` semibold for hierarchy
 * and tabular figures on `displaySmall`, the one big number on a screen.
 */
public val DsTypography: Typography =
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.merge(DsTabularFigures),
    )
