package io.github.tutushubham.device

import android.os.Environment
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowStatFs
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class StorageReaderTest {
    // ShadowStatFs counts blocks of 4096 bytes.
    @Test
    fun readsTheDataVolume() {
        ShadowStatFs.registerStats(Environment.getDataDirectory().path, 1000, 400, 300)
        val status = StorageReader(RuntimeEnvironment.getApplication()).read()
        assertEquals(1000L * 4096, status.totalBytes?.value)
        assertEquals(300L * 4096, status.availableBytes?.value)
        assertEquals(Source.Reported, status.totalBytes?.source)
    }

    @Test
    fun impossibleFiguresAreNotReported() {
        val now = Instant.EPOCH
        listOf(null to 1L, 0L to 0L, 10L to 11L, 10L to -1L, 10L to null).forEach { (total, available) ->
            val status = storageStatus(total, available, now)
            assertNull("$total $available", status.totalBytes)
            assertNull("$total $available", status.availableBytes)
        }
        assertEquals(0L, storageStatus(10, 0, now).availableBytes?.value)
    }
}
