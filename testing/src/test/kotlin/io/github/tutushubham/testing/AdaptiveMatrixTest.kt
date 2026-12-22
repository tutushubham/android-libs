package io.github.tutushubham.testing

import io.github.tutushubham.designsystem.NavigationKind
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.navigationFor
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.roundToInt

class AdaptiveMatrixTest {
    @Test
    fun coversNineFlatSizesAndBothPosturesOnTheWiderOnes() {
        assertEquals(9, adaptiveMatrix.count { it.posture == Posture.Flat })
        assertEquals(6, adaptiveMatrix.count { it.posture == Posture.Book })
        assertEquals(6, adaptiveMatrix.count { it.posture == Posture.Tabletop })
    }

    @Test
    fun everyCellClassifiesAsItsPosture() {
        adaptiveMatrix.forEach { assertEquals(it.toString(), it.posture, it.info.posture) }
    }

    @Test
    fun navigationIsABarOnCompactWidthsAndARailOtherwise() {
        adaptiveMatrix.forEach {
            val expected = if (it.info.widthClass == WidthClass.Compact) NavigationKind.Bar else NavigationKind.Rail
            assertEquals(it.toString(), expected, navigationFor(it.info))
        }
    }

    @Test
    fun foldBoundsArePixelsAtTheGivenDensityAndTheClassesStayInDp() {
        adaptiveMatrix.filter { it.posture != Posture.Flat }.forEach {
            val dense = it.copy(density = 2.625f)
            val bounds = requireNotNull(dense.fold).bounds
            val width = (it.size.widthDp * 2.625f).roundToInt()
            val height = (it.size.heightDp * 2.625f).roundToInt()
            if (it.posture == Posture.Book) {
                assertEquals(height, bounds.bottom)
                assertEquals(width / 2, bounds.left)
            } else {
                assertEquals(width, bounds.right)
                assertEquals(height / 2, bounds.top)
            }
            assertEquals(it.info.widthClass, dense.info.widthClass)
            assertEquals(it.info.heightClass, dense.info.heightClass)
        }
    }
}
