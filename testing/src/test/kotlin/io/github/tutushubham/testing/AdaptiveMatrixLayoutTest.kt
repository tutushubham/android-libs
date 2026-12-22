package io.github.tutushubham.testing

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.HingeSafe
import io.github.tutushubham.designsystem.LocalFoldProvider
import io.github.tutushubham.designsystem.MutableFoldProvider
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Renders the layouts over the whole matrix. One pixel per dp, which the fold bounds assume. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h1000dp-mdpi")
class AdaptiveMatrixLayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var cell by mutableStateOf(adaptiveMatrix.first())

    private fun check(
        cases: List<AdaptiveCase>,
        tags: List<String>,
        content: @Composable (AdaptiveCase) -> Unit,
    ) {
        rule.setContent {
            key(cell) {
                CompositionLocalProvider(LocalFoldProvider provides MutableFoldProvider(cell.fold)) {
                    Box(Modifier.size(cell.size.widthDp.dp, cell.size.heightDp.dp)) { content(cell) }
                }
            }
        }
        cases.forEach { case ->
            cell = case
            rule.waitForIdle()
            val zone = case.fold?.safeZone(16)
            tags.forEach { tag ->
                val bounds = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue("$case $tag is empty", bounds.width > 0 && bounds.height > 0)
                if (zone != null) {
                    val crosses =
                        bounds.left < zone.right && bounds.right > zone.left && bounds.top < zone.bottom && bounds.bottom > zone.top
                    assertFalse("$case $tag $bounds crosses $zone", crosses)
                }
            }
        }
    }

    @Composable
    private fun fill(tag: String) = Box(Modifier.fillMaxSize().testTag(tag))

    @Test
    fun hingeSafeNeverCrossesTheFold() = check(adaptiveMatrix, listOf("child")) { HingeSafe(info = it.info) { fill("child") } }

    @Test
    fun twoPaneNeverCrossesTheFold() =
        check(adaptiveMatrix, listOf("first", "second")) {
            TwoPane(first = { fill("first") }, second = { fill("second") }, info = it.info, scrollPanes = false)
        }

    /** A book fold is not a tabletop layout's to avoid: apps use TwoPane there. */
    @Test
    fun tabletopLayoutNeverCrossesTheFold() =
        check(adaptiveMatrix.filter { it.posture != Posture.Book }, listOf("top", "bottom")) {
            TabletopLayout(
                top = { Box(Modifier.size(100.dp).testTag("top")) },
                bottom = { Box(Modifier.size(100.dp).testTag("bottom")) },
                info = it.info,
            )
        }
}
