package io.github.tutushubham.testing

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenSizesTest {
    @Test
    fun matrixHasNineDistinctSizes() {
        assertEquals(9, screenSizeMatrix.toSet().size)
    }
}
