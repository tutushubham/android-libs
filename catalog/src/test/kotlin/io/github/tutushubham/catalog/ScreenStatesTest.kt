package io.github.tutushubham.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScreenStatesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aRequestThatOpensNothingSaysSo() {
        val provider =
            object : AccessProvider {
                override val id = AccessId.entries.first()
                override val state = MutableStateFlow(AccessState.Unavailable)

                override fun refresh() = Unit

                override fun request() = false
            }
        compose.setContent { AccessScreen { listOf(provider) } }
        compose.onNodeWithText("Open ${provider.id.name}").performClick()
        compose.onNodeWithText("${provider.id.name} is not available on this phone.").assertIsDisplayed()
    }

    @Test
    fun aNarrowShellShowsTheListAlone() {
        compose.setContent { AdaptiveShellScreen(AdaptiveInfo.of(400.dp, 800.dp)) }
        compose.onNodeWithText("First list").assertExists()
        compose.onNodeWithText("Nothing selected").assertDoesNotExist()
    }

    @Test
    fun aWideShellShowsThePlaceholderBesideIt() {
        compose.setContent { AdaptiveShellScreen(AdaptiveInfo.of(700.dp, 800.dp)) }
        compose.onNodeWithText("Nothing selected").assertExists()
    }
}
