package io.github.tutushubham.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The mapping from the platform's folding feature to [Fold]. The tracker itself, which delivers the feature,
 * is not exercised here: window-testing's publisher rule did not deliver events under Robolectric.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class WindowFoldProviderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun feature(
        state: FoldingFeature.State,
        orientation: FoldingFeature.Orientation,
    ) = FoldingFeature(compose.activity, center = 200, size = 0, state = state, orientation = orientation)

    @Test
    fun halfOpenedVerticalFeatureIsABookFold() {
        val fold = feature(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.VERTICAL).toFold()
        assertEquals(FoldOrientation.Vertical, fold.orientation)
        assertTrue(fold.halfOpened)
        assertTrue(fold.avoid)
        assertEquals(Posture.Book, AdaptiveInfo.of(400.dp, 800.dp, fold).posture)
    }

    @Test
    fun halfOpenedHorizontalFeatureIsATabletopFold() {
        val fold = feature(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.HORIZONTAL).toFold()
        assertEquals(FoldOrientation.Horizontal, fold.orientation)
        assertEquals(Posture.Tabletop, AdaptiveInfo.of(400.dp, 800.dp, fold).posture)
    }

    @Test
    fun flatFeatureIsNotHalfOpened() {
        val fold = feature(FoldingFeature.State.FLAT, FoldingFeature.Orientation.VERTICAL).toFold()
        assertFalse(fold.halfOpened)
        assertEquals(Posture.Flat, AdaptiveInfo.of(400.dp, 800.dp, fold).posture)
    }
}
