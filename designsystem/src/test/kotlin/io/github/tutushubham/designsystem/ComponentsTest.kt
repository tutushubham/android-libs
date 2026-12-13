package io.github.tutushubham.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.tutushubham.model.Source
import org.junit.Assert.assertTrue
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
                CardState.Off to "Off",
            )
        show {
            states.forEach { (state, word) -> StateCard(state, title = { Text("title $word") }, body = { Text("body") }) }
        }
        states.values.forEach { word ->
            // One heading node carries the word and the title, once; the body is not part of it.
            rule.onNodeWithText("title $word").assert(isHeading() and hasText(word) and !hasText("body"))
            rule.onNodeWithText("title $word").assert(
                SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription),
            )
        }
    }

    @Test
    fun stateCardActionsWrapInsteadOfSqueezing() {
        show {
            Box(Modifier.width(300.dp)) {
                StateCard(CardState.Off, title = { Text("t") }, body = { Text("b") }, actions = {
                    Box(Modifier.size(200.dp, 48.dp).testTag("first"))
                    Box(Modifier.size(200.dp, 48.dp).testTag("second"))
                })
            }
        }
        rule.onNodeWithTag("second", useUnmergedTree = true).assertWidthIsEqualTo(200.dp)
        val first = rule.onNodeWithTag("first", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val second = rule.onNodeWithTag("second", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(second.top >= first.bottom)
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
        rule.onNodeWithText("Result").assertIsDisplayed()
        rule.onNodeWithText("312 MB").assert(hasText("Free") and hasText("Measured"))
        rule.onNodeWithText("38 °C").assert(hasText("Temperature") and hasText("Reported by phone"))
    }

    @Test
    fun resultCardDoesNotRepeatNotReported() {
        show {
            ResultCard(rows = listOf(ResultRow("Cycles", "Not reported", null), ResultRow("Health", "Unknown", null)))
        }
        rule.onNodeWithText("Cycles").assert(
            SemanticsMatcher("says it once") { node ->
                node.config[SemanticsProperties.Text].count { it.text == "Not reported" } == 1
            },
        )
        rule.onNodeWithText("Health").assert(hasText("Not reported"))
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
