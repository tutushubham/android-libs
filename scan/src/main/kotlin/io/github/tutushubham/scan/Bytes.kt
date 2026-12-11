package io.github.tutushubham.scan

import java.util.Locale

private val UNITS = listOf("kB", "MB", "GB", "TB", "PB", "EB")

/**
 * A size in SI units, as Android's file-size formatter shows it: `999 B`, `1.5 kB`, `12.3 MB`, `150 MB`. One decimal
 * below 100, none from 100. The decimal separator follows [locale].
 */
public fun formatBytes(
    bytes: Long,
    locale: Locale = Locale.getDefault(),
): String {
    require(bytes >= 0) { "bytes must not be negative: $bytes" }
    if (bytes < 1000) return String.format(locale, "%d B", bytes)
    var value = bytes / 1000.0
    var unit = 0
    while (value >= 999.95 && unit < UNITS.lastIndex) {
        value /= 1000.0
        unit++
    }
    val number = if (value < 99.95) String.format(locale, "%.1f", value) else String.format(locale, "%.0f", value)
    return "$number ${UNITS[unit]}"
}
