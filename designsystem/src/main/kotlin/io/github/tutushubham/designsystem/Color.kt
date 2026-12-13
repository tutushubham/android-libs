package io.github.tutushubham.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * A neutral slate scheme for previews, the catalog and tests. An app passes its own brand scheme to [DsTheme];
 * this one carries no brand.
 */
public fun neutralColorScheme(darkTheme: Boolean): ColorScheme =
    if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFA5C8FF),
            onPrimary = Color(0xFF00315A),
            primaryContainer = Color(0xFF1E4876),
            onPrimaryContainer = Color(0xFFD3E4FF),
            secondary = Color(0xFFBEC6DC),
            onSecondary = Color(0xFF283141),
            secondaryContainer = Color(0xFF3E4759),
            onSecondaryContainer = Color(0xFFDAE2F9),
            tertiary = Color(0xFFD7BDE4),
            onTertiary = Color(0xFF3B2948),
            tertiaryContainer = Color(0xFF523F5F),
            onTertiaryContainer = Color(0xFFF3DAFF),
            background = Color(0xFF191C1B),
            onBackground = Color(0xFFE1E3E0),
            surface = Color(0xFF191C1B),
            onSurface = Color(0xFFE1E3E0),
            surfaceVariant = Color(0xFF43474E),
            onSurfaceVariant = Color(0xFFC3C6CF),
            outline = Color(0xFF969AA2),
            outlineVariant = Color(0xFF43474E),
            surfaceTint = Color(0xFFA5C8FF),
            surfaceDim = Color(0xFF191C1B),
            surfaceBright = Color(0xFF37393E),
            surfaceContainerLowest = Color(0xFF101314),
            surfaceContainerLow = Color(0xFF1D2022),
            surfaceContainer = Color(0xFF212426),
            surfaceContainerHigh = Color(0xFF2B2E31),
            surfaceContainerHighest = Color(0xFF36393C),
            inverseSurface = Color(0xFFE1E3E0),
            inverseOnSurface = Color(0xFF2E3135),
            inversePrimary = Color(0xFF3F5F7F),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3F5F7F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD3E4FF),
            onPrimaryContainer = Color(0xFF001C38),
            secondary = Color(0xFF565F71),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDAE2F9),
            onSecondaryContainer = Color(0xFF131C2B),
            tertiary = Color(0xFF6B5778),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF3DAFF),
            onTertiaryContainer = Color(0xFF251431),
            background = Color(0xFFFBFCF8),
            onBackground = Color(0xFF191C1B),
            surface = Color(0xFFFBFCF8),
            onSurface = Color(0xFF191C1B),
            surfaceVariant = Color(0xFFDFE3EB),
            onSurfaceVariant = Color(0xFF43474E),
            outline = Color(0xFF73777F),
            outlineVariant = Color(0xFFC3C6CF),
            surfaceTint = Color(0xFF3F5F7F),
            surfaceDim = Color(0xFFD9DAE0),
            surfaceBright = Color(0xFFFBFCF8),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF3F4F9),
            surfaceContainer = Color(0xFFEDEEF3),
            surfaceContainerHigh = Color(0xFFE7E8EE),
            surfaceContainerHighest = Color(0xFFE1E2E8),
            inverseSurface = Color(0xFF2E3135),
            inverseOnSurface = Color(0xFFF0F0F7),
            inversePrimary = Color(0xFFA5C8FF),
        )
    }

/**
 * Generic semantic roles for a state: [ok], [caution], [blocked]. Each has an on-colour and a container pair.
 * Show them with an icon and a text label, never colour alone (A6). They are fixed hues, not wallpaper colours.
 */
@Immutable
public data class StatusColors(
    val ok: Color,
    val onOk: Color,
    val okContainer: Color,
    val onOkContainer: Color,
    val caution: Color,
    val onCaution: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color,
    val blocked: Color,
    val onBlocked: Color,
    val blockedContainer: Color,
    val onBlockedContainer: Color,
)

/** Status roles for light surfaces. */
public val LightStatusColors: StatusColors =
    StatusColors(
        ok = Color(0xFF1E6B3A),
        onOk = Color(0xFFFFFFFF),
        okContainer = Color(0xFFC1EFCB),
        onOkContainer = Color(0xFF00210D),
        caution = Color(0xFF7A5900),
        onCaution = Color(0xFFFFFFFF),
        cautionContainer = Color(0xFFFFDEA3),
        onCautionContainer = Color(0xFF271900),
        blocked = Color(0xFFA8261E),
        onBlocked = Color(0xFFFFFFFF),
        blockedContainer = Color(0xFFFFDAD5),
        onBlockedContainer = Color(0xFF410002),
    )

/** Status roles for dark surfaces. */
public val DarkStatusColors: StatusColors =
    StatusColors(
        ok = Color(0xFF86D79B),
        onOk = Color(0xFF00391A),
        okContainer = Color(0xFF00522A),
        onOkContainer = Color(0xFFA3F4B5),
        caution = Color(0xFFEBC15B),
        onCaution = Color(0xFF402D00),
        cautionContainer = Color(0xFF5C4200),
        onCautionContainer = Color(0xFFFFDEA3),
        blocked = Color(0xFFFFB4AB),
        onBlocked = Color(0xFF690005),
        blockedContainer = Color(0xFF93000A),
        onBlockedContainer = Color(0xFFFFDAD6),
    )

internal val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
