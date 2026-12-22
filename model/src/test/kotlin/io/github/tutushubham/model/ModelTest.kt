package io.github.tutushubham.model

import org.junit.Assert.assertEquals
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

    @Test(expected = IllegalArgumentException::class)
    fun blankAccessIdIsRejected() {
        AccessId(" ")
    }

    @Test
    fun anAppCanAddItsOwnAccessIdAndIdsSortByValue() {
        val own = AccessId("Calls")
        assertEquals(listOf(AccessId.AllFiles, own, AccessId.Media), listOf(AccessId.Media, own, AccessId.AllFiles).sorted())
        assertEquals(AccessId.Media, AccessId("Media"))
    }
}
