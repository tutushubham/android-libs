package io.github.tutushubham.disclosure

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.testing.FakeAccessProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CAMERA = "android.permission.CAMERA"
private const val NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

private val text = DisclosureText("Camera access", "Used to scan codes.", "Continue", "Not now", "Turned off in settings.", "Open App Info")

/** Records launches and answers them when the test says so. */
private class FakeRegistry : ActivityResultRegistry() {
    val inputs = mutableListOf<Any?>()
    private var lastCode = -1

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        inputs += input
        lastCode = requestCode
    }

    fun <O> answer(result: O) = assertTrue("nothing to answer", dispatchResult(lastCode, result))
}

private class FakePermissions : PermissionReader {
    val granted = mutableSetOf<String>()
    var rationale = true

    override fun granted(permission: String) = permission in granted

    override fun rationale(permission: String) = rationale
}

private class TestLifecycle : LifecycleOwner {
    val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle get() = registry
}

@RunWith(RobolectricTestRunner::class)
class DisclosureTest {
    @get:Rule
    val rule = createComposeRule()

    private val registry = FakeRegistry()
    private val permissions = FakePermissions()
    private val lifecycle = TestLifecycle()
    private val results = mutableListOf<DisclosureResult>()

    @Composable
    private fun Host(content: @Composable () -> Unit) {
        val owner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }
        DsTheme(neutralColorScheme(false), darkTheme = false, reducedMotion = true) {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner, LocalLifecycleOwner provides lifecycle) {
                content()
            }
        }
    }

    @Composable
    private fun Requester(
        target: DisclosureTarget = DisclosureTarget.Runtime(listOf(CAMERA)),
        disclosure: DisclosureText = text,
        label: String = "Ask",
    ) {
        val requester = rememberDisclosureRequester(target, disclosure, { results += it }, permissions)
        Button(onClick = requester::launch) { Text(label) }
    }

    private fun show(content: @Composable () -> Unit = { Requester() }) = rule.setContent { Host(content) }

    private fun open() {
        rule.onNodeWithText("Ask").performClick()
        rule.onNodeWithText("Camera access").assertIsDisplayed()
    }

    private fun assertClosed() {
        rule.waitForIdle()
        rule.onNodeWithText("Camera access").assertDoesNotExist()
    }

    @Test
    fun declineRequestsNothingAndCloses() {
        show()
        open()
        rule.onNodeWithText("Not now").performClick()
        assertClosed()
        assertEquals(listOf(DisclosureResult.Declined), results)
        assertTrue(registry.inputs.isEmpty())
    }

    @Test
    fun dismissIsDeclineNeverConsent() {
        show()
        open()
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).onFirst().performSemanticsAction(SemanticsActions.Dismiss)
        rule.waitUntil(5_000) { results.isNotEmpty() }
        assertClosed()
        assertEquals(listOf(DisclosureResult.Declined), results)
        assertTrue(registry.inputs.isEmpty())
    }

    @Test
    fun acceptRequestsOnlyThenAndGrantedEndsTheFlow() {
        show()
        open()
        assertTrue(registry.inputs.isEmpty())
        rule.onNodeWithText("Continue").performClick()
        assertArrayEquals(arrayOf(CAMERA), registry.inputs.single() as Array<*>)
        assertClosed()
        assertTrue(results.isEmpty())
        registry.answer(mapOf(CAMERA to true))
        assertEquals(listOf(DisclosureResult.Granted), results)
    }

    @Test
    fun deniedInTheSystemPromptIsDeniedAndNotShownAgain() {
        show()
        open()
        rule.onNodeWithText("Continue").performClick()
        registry.answer(mapOf(CAMERA to false))
        assertClosed()
        assertEquals(listOf(DisclosureResult.Denied), results)
    }

    @Test
    fun permanentlyDeniedOffersAppInfoNext() {
        show()
        open()
        rule.onNodeWithText("Continue").performClick()
        permissions.rationale = false
        registry.answer(mapOf(CAMERA to false))
        assertEquals(listOf(DisclosureResult.PermanentlyDenied), results)

        open()
        rule.onNodeWithText("Turned off in settings.").assertIsDisplayed()
        rule.onNodeWithText("Continue").assertDoesNotExist()
        rule.onNodeWithText("Open App Info").performClick()
        val intent = registry.inputs.last() as Intent
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        permissions.granted += CAMERA
        registry.answer(ActivityResult(Activity.RESULT_CANCELED, null))
        assertEquals(DisclosureResult.Granted, results.last())
        assertClosed()
    }

    @Test
    fun alreadyGrantedShowsNothing() {
        permissions.granted += CAMERA
        show()
        rule.onNodeWithText("Ask").performClick()
        assertClosed()
        assertEquals(listOf(DisclosureResult.Granted), results)
        assertTrue(registry.inputs.isEmpty())
    }

    @Test
    fun specialAccessIsReadAgainOnlyAfterTheUserComesBack() {
        val provider = FakeAccessProvider(AccessId.UsageAccess)
        show { Requester(DisclosureTarget.Special(provider)) }
        open()
        rule.onNodeWithText("Continue").performClick()
        assertEquals(1, provider.requests)
        rule.runOnIdle { lifecycle.registry.currentState = Lifecycle.State.RESUMED }
        assertTrue(results.isEmpty())

        rule.runOnIdle {
            lifecycle.registry.currentState = Lifecycle.State.STARTED
            provider.granted = true
            lifecycle.registry.currentState = Lifecycle.State.RESUMED
        }
        assertEquals(listOf(DisclosureResult.Granted), results)
        assertClosed()
    }

    @Test
    fun specialAccessNotGrantedOnReturnIsDenied() {
        val provider = FakeAccessProvider(AccessId.UsageAccess)
        show { Requester(DisclosureTarget.Special(provider)) }
        open()
        rule.onNodeWithText("Continue").performClick()
        rule.runOnIdle {
            lifecycle.registry.currentState = Lifecycle.State.STARTED
            lifecycle.registry.currentState = Lifecycle.State.RESUMED
        }
        assertEquals(listOf(DisclosureResult.Denied), results)
    }

    @Test
    fun grantedOrUnavailableSpecialAccessShowsNothing() {
        val granted = FakeAccessProvider(AccessId.UsageAccess, granted = true)
        val unavailable =
            object : AccessProvider {
                override val id = AccessId.WriteSettings
                override val state: StateFlow<AccessState> = MutableStateFlow(AccessState.Unavailable)

                override fun refresh() = Unit

                override fun request() = false
            }
        show {
            Column {
                Requester(DisclosureTarget.Special(granted), label = "Ask")
                Requester(DisclosureTarget.Special(unavailable), label = "Ask 2")
            }
        }
        rule.onNodeWithText("Ask").performClick()
        rule.onNodeWithText("Ask 2").performClick()
        assertClosed()
        assertEquals(listOf(DisclosureResult.Granted, DisclosureResult.Denied), results)
    }

    @Test
    fun oneDeclineDoesNotCancelTheNextAccess() {
        val second = text.copy(title = "Usage access")
        show {
            val next =
                rememberDisclosureRequester(DisclosureTarget.Special(FakeAccessProvider(AccessId.UsageAccess)), second, {
                    results +=
                        it
                }, permissions)
            val first =
                rememberDisclosureRequester(DisclosureTarget.Runtime(listOf(CAMERA)), text, {
                    results += it
                    next.launch()
                }, permissions)
            Button(onClick = first::launch) { Text("Ask") }
        }
        open()
        rule.onNodeWithText("Usage access").assertDoesNotExist()
        rule.onNodeWithText("Not now").performClick()
        rule.onNodeWithText("Usage access").assertIsDisplayed()
        rule.onNodeWithText("Camera access").assertDoesNotExist()
        assertEquals(listOf(DisclosureResult.Declined), results)
    }

    @Test
    fun sheetAndPendingRequestSurviveRecreationAndDeliverOnce() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Host { Requester() } }
        open()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Camera access").assertIsDisplayed()

        rule.onNodeWithText("Continue").performClick()
        restoration.emulateSavedInstanceStateRestore()
        assertClosed()
        registry.answer(mapOf(CAMERA to false))
        rule.waitForIdle()
        assertEquals(listOf(DisclosureResult.Denied), results)
    }

    @Test
    fun talkBackReadsTheTitleFirstAndButtonsByTheirAction() {
        show()
        open()
        val pane = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Camera access")
        rule.onNode(pane).assertExists()
        rule
            .onAllNodes(hasAnyAncestor(pane) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .onFirst()
            .assertTextEquals("Camera access")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        rule.onNode(hasText("Continue") and hasClickAction() and button).assertIsDisplayed()
        rule.onNode(hasText("Not now") and hasClickAction() and button).assertIsDisplayed()
    }

    @Test
    fun largeFontScrollsTextAndKeepsStackedButtonsReachable() {
        val long = text.copy(body = (1..30).joinToString("\n") { "Body line $it" })
        rule.setContent {
            Host {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    Box(Modifier.height(320.dp)) {
                        DisclosureSheetContent(
                            long,
                            permanentlyDenied = false,
                            onAccept = {},
                            onDecline = {},
                            modifier = Modifier.testTag("sheet"),
                        )
                    }
                }
            }
        }
        val bottom = rule.onNodeWithTag("sheet").getBoundsInRoot().bottom
        val accept = rule.onNodeWithText("Continue").assertIsDisplayed().getBoundsInRoot()
        val decline = rule.onNodeWithText("Not now").assertIsDisplayed().getBoundsInRoot()
        assertTrue("decline below accept", decline.top >= accept.bottom)
        assertTrue("buttons inside the sheet", decline.bottom <= bottom)
        rule.onNodeWithText("Body line 30", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun closingTheFirstSystemDialogIsDeniedNotPermanent() {
        permissions.rationale = false
        show()
        open()
        rule.onNodeWithText("Continue").performClick()
        registry.answer(mapOf(CAMERA to false))
        assertEquals(listOf(DisclosureResult.Denied), results)

        open()
        rule.onNodeWithText("Turned off in settings.").assertDoesNotExist()
        rule.onNodeWithText("Continue").performClick()
        registry.answer(mapOf(CAMERA to false))
        assertEquals(DisclosureResult.PermanentlyDenied, results.last())
    }

    @Test
    @Config(sdk = [32])
    fun aPermissionThePlatformDoesNotDefineIsGrantedWithoutASheet() {
        rule.setContent {
            Host {
                val requester =
                    rememberDisclosureRequester(DisclosureTarget.Runtime(listOf(NOTIFICATIONS)), text, { results += it })
                Button(onClick = requester::launch) { Text("Ask") }
            }
        }
        rule.onNodeWithText("Ask").performClick()
        assertClosed()
        assertEquals(listOf(DisclosureResult.Granted), results)
        assertTrue(registry.inputs.isEmpty())
    }

    @Test
    @Config(sdk = [33])
    fun theSamePermissionIsDisclosedWhereThePlatformDefinesIt() {
        rule.setContent {
            Host {
                val requester =
                    rememberDisclosureRequester(DisclosureTarget.Runtime(listOf(NOTIFICATIONS)), text, { results += it })
                Button(onClick = requester::launch) { Text("Ask") }
            }
        }
        open()
        assertTrue(results.isEmpty())
    }

    @Test
    @Config(sdk = [32])
    fun aReplacedPermissionIsNotTreatedAsGrantedBelowItsLevel() {
        rule.setContent {
            Host {
                val requester =
                    rememberDisclosureRequester(
                        DisclosureTarget.Runtime(listOf("android.permission.READ_MEDIA_IMAGES")),
                        text,
                        { results += it },
                    )
                Button(onClick = requester::launch) { Text("Ask") }
            }
        }
        open()
        assertTrue(results.isEmpty())
    }
}
