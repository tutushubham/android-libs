package io.github.tutushubham.designsystem

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import io.github.tutushubham.model.Source
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComponentsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) = rule.setContent {
        DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) { content() }
        }
    }

    @Test
    fun sourceLabelUsesDefaultWordsAndOverride() {
        show {
            SourceLabel(Source.Reported)
            SourceLabel(Source.Measured)
            SourceLabel(Source.Estimate)
            SourceLabel(null)
            SourceLabel(Source.Measured, text = "Read just now")
        }
        listOf("Reported by phone", "Measured", "Estimate", "Not reported", "Read just now").forEach {
            rule.onNodeWithText(it).assertIsDisplayed()
        }
    }

    @Test
    fun stateCardShowsEachStateAsWordAndAnnouncesIt() {
        val states =
            mapOf(
                CardState.Granted to "Granted",
                CardState.Needed to "Needed",
                CardState.Unavailable to "Unavailable",
                CardState.Blocked to "Blocked",
            )
        show {
            states.forEach { (state, word) -> StateCard(state, title = { Text("title $word") }, body = { Text("body") }) }
        }
        states.values.forEach { word ->
            rule.onNodeWithText("title $word").assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, word),
            )
        }
    }

    @Test
    fun stateCardLabelCanBeReplaced() {
        show { StateCard(CardState.Needed, title = { Text("t") }, body = { Text("b") }, stateLabel = "Action needed") }
        rule.onNodeWithText("Action needed").assertIsDisplayed()
    }

    @Test
    fun emptyStateTitleIsAHeadingAndActionShows() {
        show { EmptyState("Nothing found", "No items match.", action = { Text("Try again") }) }
        rule.onNodeWithText("Nothing found").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText("No items match.").assertIsDisplayed()
        rule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun resultCardPairsEveryValueWithItsSource() {
        show {
            ResultCard(
                title = "Result",
                rows = listOf(ResultRow("Free", "312 MB", Source.Measured), ResultRow("Temperature", "38 °C", Source.Reported)),
            )
        }
        listOf("Result", "312 MB", "38 °C", "Measured", "Reported by phone").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun lockedBadgeShowsItsReason() {
        show { LockedBadge("In use") }
        rule.onNodeWithText("In use").assertIsDisplayed()
    }

    @Test
    fun everythingStaysVisibleAt200PercentFont() {
        show(fontScale = 2f) {
            StateCard(CardState.Blocked, title = { Text("Title") }, body = { Text("A longer body that wraps over several lines") })
            ResultCard(rows = listOf(ResultRow("Label", "1,200 MB", Source.Estimate)))
            EmptyState("Nothing found", "Because there is nothing to find.")
        }
        listOf("Blocked", "Title", "1,200 MB", "Estimate", "Nothing found").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
    }
}
