package io.github.tutushubham.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A2: text pairs 4.5:1, icons 3:1, in light and dark. */
class ContrastTest {
    private fun ratio(
        a: Color,
        b: Color,
    ): Double {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }

    private fun assertText(
        name: String,
        text: Color,
        background: Color,
    ) = assertTrue("$name text ${ratio(text, background)}", ratio(text, background) >= 4.5)

    private fun assertIcon(
        name: String,
        icon: Color,
        background: Color,
    ) = assertTrue("$name icon ${ratio(icon, background)}", ratio(icon, background) >= 3.0)

    private fun check(
        dark: Boolean,
        status: StatusColors,
    ) {
        val scheme = neutralColorScheme(dark)
        val mode = if (dark) "dark" else "light"
        assertText("$mode ok", status.onOk, status.ok)
        assertText("$mode ok container", status.onOkContainer, status.okContainer)
        assertText("$mode caution", status.onCaution, status.caution)
        assertText("$mode caution container", status.onCautionContainer, status.cautionContainer)
        assertText("$mode blocked", status.onBlocked, status.blocked)
        assertText("$mode blocked container", status.onBlockedContainer, status.blockedContainer)
        // The words over a fill cell, filled and empty, and its surface line.
        assertText("$mode cell filled", scheme.onSurface, scheme.primaryContainer)
        assertText("$mode cell empty", scheme.onSurface, scheme.surfaceContainerLow)
        assertIcon("$mode cell surface", scheme.primary, scheme.surfaceContainerLow)
        listOf("ok" to status.ok, "caution" to status.caution, "blocked" to status.blocked).forEach { (name, color) ->
            assertIcon("$mode $name on surface", color, scheme.surface)
            assertText("$mode $name on surface", color, scheme.surface)
        }
    }

    @Test
    fun lightStatusRolesPass() = check(false, LightStatusColors)

    @Test
    fun darkStatusRolesPass() = check(true, DarkStatusColors)

    @Test
    fun neutralSchemeLeavesNoBaselineSurfaceRole() {
        listOf(false, true).forEach { dark ->
            val ours = neutralColorScheme(dark)
            val base = if (dark) darkColorScheme() else lightColorScheme()
            val roles: List<(ColorScheme) -> Color> =
                listOf(
                    { it.surfaceVariant },
                    { it.onSurfaceVariant },
                    { it.outline },
                    { it.outlineVariant },
                    { it.surfaceContainerLow },
                    { it.surfaceContainer },
                    { it.surfaceContainerHigh },
                    { it.surfaceContainerHighest },
                )
            roles.forEachIndexed { i, role -> assertNotEquals("role $i $dark", role(base), role(ours)) }
        }
    }

    @Test
    fun neutralSchemePairsPass() {
        listOf(false, true).forEach { dark ->
            val s = neutralColorScheme(dark)
            assertText("primary", s.onPrimary, s.primary)
            assertText("primaryContainer", s.onPrimaryContainer, s.primaryContainer)
            assertText("secondary", s.onSecondary, s.secondary)
            assertText("secondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            assertText("tertiary", s.onTertiary, s.tertiary)
            assertText("tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
            assertText("surface", s.onSurface, s.surface)
            assertText("error", s.onError, s.error)
            assertText("errorContainer", s.onErrorContainer, s.errorContainer)
            assertText("inverse", s.inverseOnSurface, s.inverseSurface)
            assertText("inversePrimary", s.inversePrimary, s.inverseSurface)
            val surfaces =
                listOf(
                    s.background,
                    s.surface,
                    s.surfaceVariant,
                    s.surfaceDim,
                    s.surfaceBright,
                    s.surfaceContainerLowest,
                    s.surfaceContainerLow,
                    s.surfaceContainer,
                    s.surfaceContainerHigh,
                    s.surfaceContainerHighest,
                )
            surfaces.forEachIndexed { i, surface ->
                assertText("onSurface $i $dark", s.onSurface, surface)
                assertText("onSurfaceVariant $i $dark", s.onSurfaceVariant, surface)
                assertIcon("primary $i $dark", s.primary, surface)
                assertIcon("outline $i $dark", s.outline, surface)
            }
        }
    }
}
