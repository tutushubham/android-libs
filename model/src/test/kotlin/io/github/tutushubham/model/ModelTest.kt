package io.github.tutushubham.model

import org.junit.Assert.assertNull
import org.junit.Test

class ModelTest {
    @Test(expected = IllegalArgumentException::class)
    fun blankFeatureIdIsRejected() {
        FeatureId(" ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeCountIsRejected() {
        ActionResult(ActionStatus.Done, count = -1)
    }

    @Test
    fun resultWithoutMeasurementCarriesNoNumber() {
        assertNull(ActionResult(ActionStatus.Done, count = 0).measured)
    }
}
