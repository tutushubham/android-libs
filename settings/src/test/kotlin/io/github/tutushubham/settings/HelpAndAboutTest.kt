package io.github.tutushubham.settings

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.HelpEntry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private data object TestRoute : NavKey

private class Feature(
    name: String,
    override val title: Int,
    override val help: List<HelpEntry>,
) : FeatureEntry {
    override val id = FeatureId(name)
    override val icon = android.R.drawable.ic_menu_help
    override val tier = Tier.L0
    override val distributionClass = DistributionClass.PS
    override val route = TestRoute

    override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) = Unit

    @Composable
    override fun HomeCard(onOpen: () -> Unit) = Unit
}

private val registry =
    FeatureRegistry(
        listOf(
            Feature("memory", android.R.string.ok, listOf(HelpEntry(android.R.string.copy, android.R.string.selectAll))),
            Feature("battery", android.R.string.cancel, emptyList()),
        ),
    )

private val about =
    AboutInfo(
        appName = "Sample",
        versionName = "1.2.0",
        versionCode = 7,
        maker = "Made by Someone",
        privacy = "No internet permission. Nothing leaves this phone.",
        contact = AboutContact("Email the developer", "dev@example.com"),
        flavorLine = "Advanced tools: included",
        licenses = listOf(License("Some library", "Apache License 2.0 text")),
    )

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp")
// Real text measurement, so the 200% font checks mean something.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HelpAndAboutTest {
    @get:Rule
    val rule = createComposeRule()

    private fun themed(
        fontScale: Float,
        content: @Composable () -> Unit,
    ): @Composable () -> Unit =
        {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) { content() }
            }
        }

    private fun show(
        fontScale: Float = 1f,
        screen: @Composable () -> Unit,
    ) = rule.setContent(themed(fontScale, screen))

    @Test
    fun helpHasOneTopicPerFeatureThenTheExtrasAndRejectsARepeatedId() {
        val guide = HelpTopic("elevated", android.R.string.paste, emptyList())

        assertEquals(listOf("battery", "memory", "elevated"), helpTopics(registry, listOf(guide)).map { it.id })
        assertThrows(IllegalArgumentException::class.java) { helpTopics(registry, listOf(guide.copy(id = "memory"))) }
    }

    @Test
    fun helpListShowsEveryTopicAndOpensOne() {
        var opened: HelpTopic? = null
        show { HelpList(helpTopics(registry), { opened = it }) }

        rule.onNodeWithText("Cancel").assertIsDisplayed()
        rule.onNodeWithText("OK").performClick()
        assertEquals("memory", opened?.id)
    }

    @Test
    fun helpDetailShowsItsEntriesAtDoubleFont() {
        show(fontScale = 2f) { HelpDetail(helpTopics(registry).last()) }

        rule.onNodeWithText("Copy").assertIsDisplayed()
        rule.onNodeWithText("Select all").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aboutShowsEveryFieldCopiesTheVersionAndKeepsAnOpenLicense() {
        var contacted: AboutContact? = null
        var policy = 0
        val restoration = StateRestorationTester(rule)
        restoration.setContent(themed(1f) { AboutScreen(about, { contacted = it }, onPrivacyPolicy = { policy++ }) })

        listOf("Sample", "Made by Someone", "Advanced tools: included", about.privacy).forEach {
            rule.onNodeWithText(it).assertExists()
        }
        val version = rule.onNodeWithText("1.2.0 (7)")
        val actions = version.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals("Copy version", actions.single().label)
        version.performSemanticsAction(SemanticsActions.OnLongClick)
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        assertEquals("1.2.0 (7)", clipboard.primaryClip?.getItemAt(0)?.text)
        rule.onNodeWithText("Email the developer").performScrollTo().performClick()
        assertEquals(about.contact, contacted)
        rule.onNodeWithText("Privacy policy").performScrollTo().performClick()
        assertEquals(1, policy)

        rule.onNodeWithText("Apache License 2.0 text").assertDoesNotExist()
        rule.onNodeWithText("Some library").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Apache License 2.0 text").assertExists()
        val state = rule.onNodeWithText("Some library").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Expanded", state)
    }

    @Test
    fun aboutHidesWhatTheAppDidNotGive() {
        show { AboutScreen(about.copy(contact = AboutContact("Email the developer", " "), flavorLine = null), {}) }

        rule.onNodeWithText("Email the developer").assertDoesNotExist()
        rule.onNodeWithText("Advanced tools", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Privacy policy").assertDoesNotExist()
    }

    @Test
    fun aboutAtDoubleFontReachesTheLastRowInsideTheScreen() {
        show(fontScale = 2f) { AboutScreen(about, {}, onPrivacyPolicy = {}) }
        val width = rule.onRoot().getUnclippedBoundsInRoot().right

        val last = rule.onNodeWithText("Some library").performScrollTo()
        last.assertIsDisplayed()
        assertTrue(last.getUnclippedBoundsInRoot().right <= width)
    }

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    fun aboutSplitsAroundAVerticalFold() {
        show { AboutScreen(about, {}, adaptive = AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640))) }

        assertTrue(rule.onNodeWithText("Made by Someone").getUnclippedBoundsInRoot().right <= 400.dp)
        assertTrue(rule.onNodeWithText("Some library").getUnclippedBoundsInRoot().left >= 400.dp)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp-mdpi")
    fun aboutPutsIdentityAboveAHorizontalFold() {
        val fold = tabletopFold(400, 800).copy(bounds = IntRect(0, 400, 400, 400))
        show { AboutScreen(about, {}, adaptive = AdaptiveInfo.of(400.dp, 800.dp, fold)) }

        assertTrue(rule.onNodeWithText("Made by Someone").getUnclippedBoundsInRoot().bottom <= 400.dp)
        assertTrue(rule.onNodeWithText("Some library").getUnclippedBoundsInRoot().top >= 400.dp)
    }

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    fun aboutKeepsTheOpenLicenseScrollAndSlotStateAcrossLivePostureChanges() {
        val flat = AdaptiveInfo.of(800.dp, 640.dp, null)
        var adaptive by mutableStateOf(flat)
        val licence = List(80) { "Line $it" }.joinToString("\n")
        show {
            AboutScreen(about.copy(licenses = listOf(License("Long library", licence))), {}, adaptive = adaptive) {
                var taps by remember { mutableStateOf(0) }
                Text("Taps $taps", Modifier.clickable { taps++ })
            }
        }

        rule.onNodeWithText("Long library").performScrollTo().performClick()
        rule.onNodeWithText("Taps 0").performScrollTo().performClick()
        listOf(
            AdaptiveInfo.of(800.dp, 640.dp, bookFold(800, 640)),
            AdaptiveInfo.of(800.dp, 640.dp, tabletopFold(800, 640)),
            flat,
        ).forEach {
            adaptive = it
            rule.waitForIdle()
            rule.onNodeWithText(licence).assertExists()
            // Not back at the top. The exact line differs, since the text rewraps at another width.
            rule.onNodeWithText("Taps 1").assertExists()
            rule.onNodeWithText(about.privacy).assertIsNotDisplayed()
        }
    }
}
