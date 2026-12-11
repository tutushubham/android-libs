package io.github.tutushubham.scan

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class BytesTest {
    private fun us(bytes: Long) = formatBytes(bytes, Locale.US)

    @Test
    fun bytesBelowOneThousandStayWhole() {
        assertEquals("0 B", us(0))
        assertEquals("999 B", us(999))
    }

    @Test
    fun siUnitsWithOneDecimalBelowOneHundred() {
        assertEquals("1.0 kB", us(1_000))
        assertEquals("1.5 kB", us(1_500))
        assertEquals("12.3 MB", us(12_345_678))
        assertEquals("100 kB", us(99_950))
        assertEquals("150 MB", us(150_000_000))
        assertEquals("1.0 MB", us(999_950))
        assertEquals("2.0 GB", us(2_000_000_000))
        assertEquals("9.2 EB", us(Long.MAX_VALUE))
    }

    @Test
    fun decimalSeparatorFollowsTheLocale() = assertEquals("1,5 MB", formatBytes(1_500_000, Locale.GERMANY))

    @Test(expected = IllegalArgumentException::class)
    fun negativeIsRejected() {
        formatBytes(-1, Locale.US)
    }
}
