package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.scan.ScanEvent
import io.github.tutushubham.scan.Scanner
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h2000dp")
class CatalogIndexTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsEveryEntry() {
        compose.setContent { MaterialTheme { CatalogIndex(catalogEntries) } }

        catalogEntries.forEach {
            compose.onNodeWithText(it.id.value).assertIsDisplayed()
            compose.onNodeWithText(it.summary).assertIsDisplayed()
        }
    }

    @Test
    fun screensRenderTheirContent() {
        compose.setContent {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) {
                TokensScreen()
                ComponentsScreen()
            }
        }

        compose.onNodeWithText("Status roles").assertExists()
        compose.onNodeWithText("StateCard").assertExists()
    }

    @Test
    fun deviceAndSettingsScreensReadTheirLibraries() {
        compose.setContent {
            DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) {
                Column {
                    Box(Modifier.height(1000.dp)) { DeviceScreen() }
                    Box(Modifier.height(1000.dp)) { SettingsScreen() }
                }
            }
        }

        compose.onNodeWithText("Memory").assertExists()
        compose.onNodeWithText("Haptic feedback").assertIsOn()
        compose.onNodeWithText("Haptic feedback").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("Haptic feedback") and isOff()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun everyEntryWithAScreenOpens() {
        var current by mutableStateOf<(@Composable () -> Unit)?>(null)
        compose.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { current?.invoke() } }

        catalogEntries.mapNotNull { it.content }.forEach {
            current = it
            compose.waitForIdle()
        }
    }

    @Test
    fun scanFindsTheSampleFolderAndCancelLeavesIdle() {
        compose.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { ScanScreen() } }

        compose.onNodeWithText("Scan sample folder").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Found 6 files, 3.2 MB")).fetchSemanticsNodes().isNotEmpty() }
        val row = compose.onNode(hasText("backup.bin, 2.0 MB")).fetchSemanticsNode().config
        assertEquals("backup.bin, 2.0 MB", row[SemanticsProperties.Text].first().text)
        assertFalse(row.contains(SemanticsProperties.ContentDescription))
        compose.onNodeWithText("/storage/emulated/0/DCIM/Camera/a.jpg: user media, never deleted").assertExists()
        compose.onNodeWithText("Back").performClick()

        compose.onNodeWithText("Scan a missing folder").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Could not read the folder")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Back").performClick()
    }

    @Test
    fun anEmptyFolderShowsTheEmptyState() {
        compose.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { ScanScreen() } }

        compose.onNodeWithText("Scan an empty folder").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("No files found")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("The folder exists but holds no files.").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Scan an empty folder").assertExists()
    }

    @Test
    fun cancelLeavesIdleWithNoStaleProgress() {
        val running =
            object : Scanner {
                override fun scan() =
                    flow<ScanEvent> {
                        emit(ScanEvent.Progress(100, 3_200_000))
                        awaitCancellation()
                    }
            }
        compose.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { ScanScreen { running } } }

        compose.onNodeWithText("Scan sample folder").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Scanned 100 files, 3.2 MB so far")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Cancel scan").performClick()

        compose.onNodeWithText("Scan cancelled. No results kept.").assertExists()
        compose.onNodeWithText("Scan sample folder").assertExists()
        compose.onNodeWithText("Cancel scan").assertDoesNotExist()
    }

    @Test
    fun theRegistryHomeOpensAFeatureItsDetailAndComesBack() {
        compose.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { FeaturesScreen() } }

        compose.onNodeWithText("Battery (PS)").performClick()
        compose.onNodeWithText("Screen of Battery").assertExists()
        compose.onNodeWithText("Open Battery detail").performClick()
        compose.onNodeWithText("Detail of Battery").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Screen of Battery").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Cache (PP)").assertExists()
    }

    @Test
    fun theFeatureBackStackSurvivesStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false) { FeaturesScreen() } }

        compose.onNodeWithText("Battery (PS)").performClick()
        compose.onNodeWithText("Open Battery detail").performClick()
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Detail of Battery").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Screen of Battery").assertExists()
    }
}
