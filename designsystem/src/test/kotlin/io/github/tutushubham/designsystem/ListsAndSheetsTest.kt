package io.github.tutushubham.designsystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListsAndSheetsTest {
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

    private val groups =
        listOf(
            SelectableGroup(
                "Group A",
                listOf(SelectableItem("a1"), SelectableItem("a2"), SelectableItem("a3", lockedReason = "In use")),
            ),
        )

    @Composable
    private fun list(selected: MutableState<Set<String>>) =
        SelectableList(
            groups = groups,
            selected = selected.value,
            onSelectionChange = { selected.value = it },
            row = { Text("row ${it.key}") },
            totals = { Text("Total") },
        )

    @Test
    fun aLockedRowIsAnnouncedWithItsReason() {
        val selected = mutableStateOf(emptySet<String>())
        show { list(selected) }
        // The row merges its children, so TalkBack reads the reason with the name (android-libs#36).
        rule.onNodeWithText("row a3").assert(hasText("In use")).assertIsNotEnabled()
    }

    @Test
    fun rowsToggleAndTotalsShow() {
        val selected = mutableStateOf(emptySet<String>())
        show { list(selected) }
        rule.onNodeWithText("Total").assertIsDisplayed()
        rule.onNodeWithText("row a1").performClick()
        assertEquals(setOf("a1"), selected.value)
        rule.onNodeWithText("row a1").performClick()
        assertEquals(emptySet<String>(), selected.value)
    }

    @Test
    fun lockedRowShowsItsReasonAndCannotBeSelected() {
        val selected = mutableStateOf(emptySet<String>())
        show { list(selected) }
        rule.onNodeWithText("In use").assertIsDisplayed()
        rule.onNodeWithText("row a3").assertIsNotEnabled()
        rule.onNodeWithText("row a3").performClick()
        assertFalse("a3" in selected.value)
    }

    @Test
    fun groupSelectsOnlyUnlockedRows() {
        val selected = mutableStateOf(emptySet<String>())
        show { list(selected) }
        rule.onNodeWithText("Group A").performClick()
        assertEquals(setOf("a1", "a2"), selected.value)
        rule.onNodeWithText("Group A").performClick()
        assertEquals(emptySet<String>(), selected.value)
    }

    private data class SameText(
        val n: Int,
    ) {
        override fun toString() = "same"
    }

    @Test
    fun repeatedTitlesAndKeyTextsDoNotCrash() {
        val repeated =
            listOf(
                SelectableGroup("Twin", listOf(SelectableItem(SameText(1)), SelectableItem(SameText(2)))),
                SelectableGroup("Twin", listOf(SelectableItem(SameText(3)))),
            )
        show {
            SelectableList(groups = repeated, selected = emptySet(), onSelectionChange = {}, row = { Text("row ${it.key.n}") })
        }
        rule.onNodeWithText("row 3").assertIsDisplayed()
    }

    @Test
    fun rowsAndHeadersAreTappableAcrossTheWholeWidth() {
        show {
            SelectableList(
                groups = groups,
                selected = emptySet(),
                onSelectionChange = {},
                row = { Text("row ${it.key}") },
                modifier = Modifier.width(300.dp),
            )
        }
        rule.onNodeWithText("row a1").assertWidthIsEqualTo(300.dp)
        // The header leaves 48dp for the expand button.
        rule.onNodeWithText("Group A").assertWidthIsEqualTo(252.dp)
    }

    @Test
    fun theGroupHeaderAnnouncesHowManyAreSelected() {
        val selected = mutableStateOf(setOf("a1"))
        show { list(selected) }
        rule.onNodeWithText("Group A").assert(hasText("1 of 2 selected"))
        rule.onNodeWithText("row a2").performClick()
        rule.onNodeWithText("Group A").assert(hasText("2 of 2 selected"))
    }

    @Test
    fun aGroupWithOnlyLockedRowsShowsNoCount() {
        val locked = listOf(SelectableGroup("Protected", listOf(SelectableItem("p", lockedReason = "System app"))))
        show { SelectableList(groups = locked, selected = emptySet(), onSelectionChange = {}, row = { Text(it.key) }) }
        rule.onNodeWithText("0 of 0 selected", substring = true).assertDoesNotExist()
    }

    @Test
    fun collapsingHidesTheRowsAndKeepsTheSelection() {
        val selected = mutableStateOf(setOf("a1"))
        val restoration = StateRestorationTester(rule)
        restoration.setContent { list(selected) }
        rule.onNodeWithContentDescription("Collapse Group A").performClick()
        rule.onNodeWithText("row a1").assertDoesNotExist()
        rule.onNodeWithText("Group A").assert(hasText("1 of 2 selected"))
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("row a1").assertDoesNotExist()
        rule.onNodeWithContentDescription("Expand Group A").performClick()
        rule.onNodeWithText("row a1").assertIsOn()
        assertEquals(setOf("a1"), selected.value)
    }

    @Test
    fun aReadOnlyListShowsTheSelectionAndChangesNothing() {
        val emitted = mutableListOf<Set<String>>()
        show {
            SelectableList(
                groups = groups,
                selected = setOf("a1"),
                onSelectionChange = { emitted += it },
                row = { Text("row ${it.key}") },
                readOnly = true,
            )
        }
        rule
            .onNodeWithText("row a1")
            .assertIsOn()
            .assertIsNotEnabled()
            .performClick()
        rule.onNodeWithText("Group A").assertIsNotEnabled().performClick()
        assertEquals(emptyList<Set<String>>(), emitted)
        rule.onNodeWithContentDescription("Collapse Group A").performClick()
        rule.onNodeWithText("row a1").assertDoesNotExist()
    }

    @Test
    fun theCallerCanPadAndScrollTheList() {
        val state = LazyListState()
        show {
            SelectableList(
                groups = groups,
                selected = emptySet(),
                onSelectionChange = {},
                row = { Text("row ${it.key}") },
                state = state,
                contentPadding = PaddingValues(top = 40.dp),
            )
        }
        rule.waitForIdle()
        assertTrue(state.layoutInfo.beforeContentPadding > 0)
    }

    @Test
    fun adSlotShowsLabelAndContent() {
        show { AdSlotFrame(content = { Text("creative") }) }
        rule.onNodeWithText("Ad").assertIsDisplayed()
        rule.onNodeWithText("creative").assertIsDisplayed()
    }

    @Test
    fun adSlotWithoutContentHasNoFrameAndNoLabel() {
        show { AdSlotFrame(content = null) }
        rule.onNodeWithText("Ad").assertDoesNotExist()
    }

    @Test
    fun adSlotWithEmptyContentCollapsesToZeroHeight() {
        show { AdSlotFrame(modifier = Modifier.testTag("slot"), content = { Box(Modifier) }) }
        rule.onNodeWithTag("slot").assertHeightIsEqualTo(0.dp)
    }

    @Test
    fun adSlotIsOneFocusTargetReadAsAdvertisement() {
        show { AdSlotFrame(content = { Text("creative") }) }
        rule.onNodeWithContentDescription("Advertisement").assert(hasText("Ad")).assert(hasText("creative"))
    }

    @Test
    fun adSlotDrawsItsTopClearanceOnlyWhenLoaded() {
        show {
            Column {
                AdSlotFrame(modifier = Modifier.testTag("slot"), content = { Box(Modifier.height(50.dp)) })
                AdSlotFrame(modifier = Modifier.testTag("empty"), label = "Empty", content = { Box(Modifier) })
            }
        }
        val slotTop = rule.onNodeWithTag("slot").getBoundsInRoot().top
        val labelTop = rule.onNodeWithText("Ad", useUnmergedTree = true).getBoundsInRoot().top
        // 24dp clearance (space.l) plus the 8dp frame padding (space.s)
        assertEquals(32f, (labelTop - slotTop).value, 0.5f)
        rule.onNodeWithTag("empty").assertHeightIsEqualTo(0.dp)
    }

    @Test
    fun adSlotMeasuresUnderUnboundedWidth() {
        show {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                AdSlotFrame(modifier = Modifier.testTag("slot"), content = { Box(Modifier.width(100.dp).height(50.dp)) })
            }
        }
        rule.onNodeWithTag("slot").assertIsDisplayed()
        val bounds = rule.onNodeWithTag("slot").getBoundsInRoot()
        // The content width plus the 8dp frame padding on each side
        assertEquals(116f, (bounds.right - bounds.left).value, 0.5f)
    }

    @Test
    fun adSlotLabelCanBeReplaced() {
        show { AdSlotFrame(label = "Sponsored", content = { Box(Modifier.height(50.dp)) { Text("creative") } }) }
        rule.onNodeWithText("Sponsored").assertIsDisplayed()
    }

    @Test
    fun confirmButtonRepeatsTheVerbAndActionsFire() {
        var confirmed = false
        var cancelled = false
        show {
            ConfirmSheetContent(
                verb = "Delete 12 files",
                summary = listOf("48 MB will be removed"),
                onConfirm = { confirmed = true },
                onCancel = { cancelled = true },
                notAffected = "Other files are not touched",
                undoNote = "This cannot be undone",
            )
        }
        assertEquals(2, rule.onAllNodesWithText("Delete 12 files").fetchSemanticsNodes().size)
        rule.onNodeWithText("48 MB will be removed").assertIsDisplayed()
        rule.onNodeWithText("Other files are not touched").assertIsDisplayed()
        rule.onNodeWithText("This cannot be undone").assertIsDisplayed()
        rule.onNode(hasText("Delete 12 files") and hasClickAction()).performClick()
        rule.onNodeWithText("Cancel").performClick()
        assertTrue(confirmed && cancelled)
    }

    @Test
    fun confirmSheetShowsAtLargeFont() {
        show(fontScale = 2f) { ConfirmSheet("Delete 12 files", listOf("48 MB"), onConfirm = {}, onDismiss = {}) }
        rule.onNodeWithText("48 MB").assertIsDisplayed()
        rule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun preselectedLockedKeyIsUnselectedAndStripped() {
        val selected = mutableStateOf(setOf("a3"))
        show { list(selected) }
        rule.onNodeWithText("row a3").assertIsOff()
        rule.waitForIdle()
        assertEquals(emptySet<String>(), selected.value)
    }

    @Test
    fun lockedKeyNeverLeavesInAnEmittedSet() {
        val emitted = mutableListOf<Set<String>>()
        show {
            SelectableList(
                groups = groups,
                selected = setOf("a1", "a3"),
                onSelectionChange = { emitted += it },
                row = { Text("row ${it.key}") },
            )
        }
        rule.onNodeWithText("Group A").performClick()
        rule.onNodeWithText("row a2").performClick()
        assertTrue(emitted.size >= 3)
        assertTrue(emitted.none { "a3" in it })
        assertTrue(setOf("a1", "a2") in emitted)
    }

    @Test
    fun adSlotWithContentThatEmitsNothingCollapses() {
        show { AdSlotFrame(modifier = Modifier.testTag("slot"), content = {}) }
        rule.onNodeWithTag("slot").assertHeightIsEqualTo(0.dp)
        rule.onNodeWithText("Ad").assertIsNotDisplayed()
    }

    @Test
    fun adSlotShowsEveryNodeTheContentEmits() {
        show {
            AdSlotFrame(
                content = {
                    Text("first")
                    TextButton(onClick = {}) { Text("second") }
                },
            )
        }
        rule.onNodeWithText("first").assertIsDisplayed()
        rule.onNodeWithText("second").assertIsDisplayed()
        // The slot merges its semantics, so the text node itself is in the unmerged tree.
        val first = rule.onNodeWithText("first", useUnmergedTree = true).getBoundsInRoot()
        val second = rule.onNode(hasText("second") and hasClickAction()).getBoundsInRoot()
        assertTrue(second.top >= first.bottom)
    }

    @Test
    fun confirmFiresOncePerShowing() {
        var confirms = 0
        show { ConfirmSheetContent("Delete 12 files", listOf("48 MB"), onConfirm = { confirms++ }, onCancel = {}) }
        val confirm = rule.onNode(hasText("Delete 12 files") and hasClickAction())
        confirm.performClick()
        confirm.assertIsNotEnabled()
        confirm.performClick()
        assertEquals(1, confirms)
    }

    @Test
    fun longConfirmTextScrollsWithButtonsPinnedAtLargeFontAndShortHeight() {
        val lines = (1..20).map { "Summary line $it" }
        show(fontScale = 2f) {
            Box(Modifier.height(240.dp)) {
                ConfirmSheetContent("Delete 12 files", lines, onConfirm = {}, onCancel = {}, modifier = Modifier.testTag("sheet"))
            }
        }
        val bottom = rule.onNodeWithTag("sheet").getBoundsInRoot().bottom
        assertTrue(rule.onNodeWithText("Cancel").getBoundsInRoot().bottom <= bottom)
        assertTrue(rule.onNode(hasText("Delete 12 files") and hasClickAction()).getBoundsInRoot().bottom <= bottom)
        rule.onNodeWithText("Cancel").assertIsDisplayed()
        rule.onNodeWithText("Summary line 20").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun confirmTextShowsUnderAScrollingParent() {
        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ConfirmSheetContent("Delete 12 files", listOf("48 MB will be removed"), onConfirm = {}, onCancel = {})
            }
        }
        rule.onNode(hasText("Delete 12 files") and !hasClickAction()).assertIsDisplayed()
        rule.onNodeWithText("48 MB will be removed").assertIsDisplayed()
        rule.onNodeWithText("Cancel").assertIsDisplayed()
    }
}
