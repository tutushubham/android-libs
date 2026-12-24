package io.github.tutushubham.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp")
class SurfacesTest {
    @get:Rule
    val rule = createComposeRule()

    private fun ratio(
        a: Color,
        b: Color,
    ): Double {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }

    @Test
    fun textOnTheDerivedGradientPassesContrast() {
        listOf(false, true).forEach { dark ->
            val s = neutralColorScheme(dark)
            val gradient = dsGradient(s)
            assertNotEquals(gradient.top, gradient.bottom)
            listOf(gradient.top, gradient.bottom).forEach { back ->
                assertTrue("onBackground $dark ${ratio(s.onBackground, back)}", ratio(s.onBackground, back) >= 4.5)
                assertTrue("onSurfaceVariant $dark ${ratio(s.onSurfaceVariant, back)}", ratio(s.onSurfaceVariant, back) >= 4.5)
                assertTrue("primary $dark ${ratio(s.primary, back)}", ratio(s.primary, back) >= 3.0)
            }
        }
    }

    @Test
    fun theThemeTakesTheAppsGradientAndWallpaperColoursReplaceIt() {
        val brand = DsGradient(Color.Red, Color.Blue)
        val seen = mutableListOf<Pair<DsGradient, ColorScheme>>()
        rule.setContent {
            listOf(brand to false, null to false, brand to true).forEach { (gradient, dynamic) ->
                DsTheme(neutralColorScheme(true), darkTheme = true, dynamicColor = dynamic, gradient = gradient) {
                    seen += DsTokens.gradient to MaterialTheme.colorScheme
                }
            }
        }
        rule.waitForIdle()
        assertEquals(brand, seen[0].first)
        assertEquals(dsGradient(neutralColorScheme(true)), seen[1].first)
        assertEquals(dsGradient(seen[2].second), seen[2].first)
        assertNotEquals(brand, seen[2].first)
    }

    @Test
    fun numbersAreLightAndTabularAndTheFillSnapsWithoutAnimations() {
        var styles: DsNumberStyles? = null
        val specs = mutableListOf<FiniteAnimationSpec<Float>>()
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                styles = DsTokens.numbers
                specs += dsFillSpec<Float>()
            }
            DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = false) { specs += dsFillSpec<Float>() }
        }
        rule.waitForIdle()
        val all = with(styles!!) { listOf(hero, large, medium) }
        all.forEach {
            assertEquals(FontWeight.Light, it.fontWeight)
            assertEquals("tnum", it.fontFeatureSettings)
        }
        assertTrue(specs.first() is SnapSpec)
        assertFalse(specs.last() is SnapSpec)
    }

    @Test
    fun aClickableTileIsOneButtonOfAtLeast48dp() {
        var clicks = 0
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false) {
                ScreenBackground {
                    Tile(onClick = { clicks++ }) {
                        Text("a")
                        Text("b")
                    }
                }
            }
        }
        val tile = rule.onNode(hasText("a") and hasText("b") and hasClickAction())
        tile.assertHeightIsAtLeast(48.dp)
        tile.assertWidthIsAtLeast(48.dp)
        assertEquals(Role.Button, tile.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        tile.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun aPlainTileCannotBeClicked() {
        rule.setContent { DsTheme(neutralColorScheme(false), darkTheme = false) { Tile { Text("a") } } }
        rule.onNode(hasClickAction()).assertDoesNotExist()
        rule.onNode(hasText("a")).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp", fontScale = 2f)
    fun theHeroIsOneItemAndIsNotCutAt200PercentFont() {
        rule.setContent {
            DsTheme(neutralColorScheme(false), darkTheme = false) {
                HeroNumber("Not reported", "battery temperature since you opened this screen", unit = "GB")
            }
        }
        val node =
            rule.onNode(
                hasText("Not reported") and hasText("GB") and hasText("battery temperature since you opened this screen"),
            )
        node.assertIsDisplayed()
        listOf("Not reported", "GB", "battery temperature since you opened this screen").forEach { text ->
            val layouts = mutableListOf<TextLayoutResult>()
            rule
                .onNode(hasText(text), useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult]
                .action!!(layouts)
            val layout = layouts.single()
            assertEquals(2f, layout.layoutInput.density.fontScale)
            assertFalse("cut: $text", layout.didOverflowHeight)
            assertFalse("ellipsized: $text", (0 until layout.lineCount).any(layout::isLineEllipsized))
        }
    }
}

private fun <T> androidx.compose.ui.semantics.SemanticsConfiguration.getOrNull(
    key: androidx.compose.ui.semantics.SemanticsPropertyKey<T>,
): T? = if (contains(key)) get(key) else null
