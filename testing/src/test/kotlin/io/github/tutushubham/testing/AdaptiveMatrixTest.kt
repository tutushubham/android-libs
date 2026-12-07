package io.github.tutushubham.testing

import io.github.tutushubham.designsystem.NavigationKind
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.navigationFor
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
