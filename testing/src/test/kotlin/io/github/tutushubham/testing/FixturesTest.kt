package io.github.tutushubham.testing

import org.junit.Assert.assertEquals
import org.junit.Test

class FixturesTest {
    @Test
    fun measurementUsesTheFixedInstant() {
        assertEquals(testInstant, testMeasurement(1).timestamp)
    }
}
