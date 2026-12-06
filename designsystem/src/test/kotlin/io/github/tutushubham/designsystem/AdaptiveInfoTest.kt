package io.github.tutushubham.designsystem

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T0: layout inputs over a size x posture matrix, no rendering. */
class AdaptiveInfoTest {
    private val book = Fold(IntRect(390, 0, 410, 800), FoldOrientation.Vertical, halfOpened = true)
    private val tabletop = Fold(IntRect(0, 390, 800, 410), FoldOrientation.Horizontal, halfOpened = true)
    private val flatSeparating = Fold(IntRect(390, 0, 410, 800), FoldOrientation.Vertical, halfOpened = false, separating = true)
    private val flatSoft = Fold(IntRect(390, 0, 410, 800), FoldOrientation.Vertical, halfOpened = false, separating = false)

    @Test
    fun widthClassBoundaries() {
        assertEquals(WidthClass.Compact, AdaptiveInfo.of(599.dp, 800.dp).widthClass)
        assertEquals(WidthClass.Medium, AdaptiveInfo.of(600.dp, 800.dp).widthClass)
        assertEquals(WidthClass.Medium, AdaptiveInfo.of(839.dp, 800.dp).widthClass)
        assertEquals(WidthClass.Expanded, AdaptiveInfo.of(840.dp, 800.dp).widthClass)
    }

    @Test
    fun heightClassBoundaries() {
        assertEquals(HeightClass.Compact, AdaptiveInfo.of(400.dp, 479.dp).heightClass)
        assertEquals(HeightClass.Medium, AdaptiveInfo.of(400.dp, 480.dp).heightClass)
        assertEquals(HeightClass.Medium, AdaptiveInfo.of(400.dp, 899.dp).heightClass)
        assertEquals(HeightClass.Expanded, AdaptiveInfo.of(400.dp, 900.dp).heightClass)
    }

    @Test
    fun postureFollowsTheFold() {
        assertEquals(Posture.Flat, AdaptiveInfo.of(400.dp, 800.dp, null).posture)
        assertEquals(Posture.Book, AdaptiveInfo.of(700.dp, 800.dp, book).posture)
        assertEquals(Posture.Tabletop, AdaptiveInfo.of(400.dp, 800.dp, tabletop).posture)
        assertEquals(Posture.Flat, AdaptiveInfo.of(700.dp, 800.dp, flatSeparating).posture)
        assertEquals(Posture.Flat, AdaptiveInfo.of(700.dp, 800.dp, flatSoft).posture)
    }

    @Test
    fun matrixOfSizesAndPosturesClassifiesEveryCell() {
        val widths = listOf(360, 411, 600, 840)
        val folds = listOf<Fold?>(null, book, tabletop)
        widths.forEach { width ->
            folds.forEach { fold ->
                val info = AdaptiveInfo.of(width.dp, 800.dp, fold)
                val expectedWidth =
                    when {
                        width < 600 -> WidthClass.Compact
                        width < 840 -> WidthClass.Medium
                        else -> WidthClass.Expanded
                    }
                assertEquals("$width $fold", expectedWidth, info.widthClass)
                assertEquals(fold, info.fold)
            }
        }
    }

    @Test
    fun onlySeparatingOrOccludingFoldsAreAvoided() {
        assertTrue(book.avoid)
        assertTrue(flatSeparating.avoid)
        assertTrue(flatSoft.copy(occluding = true).avoid)
        assertFalse(flatSoft.avoid)
    }

    @Test
    fun safeZoneWidensAcrossTheFoldOnly() {
        assertEquals(IntRect(374, 0, 426, 800), book.safeZone(16))
        assertEquals(IntRect(0, 374, 800, 426), tabletop.safeZone(16))
    }
}
