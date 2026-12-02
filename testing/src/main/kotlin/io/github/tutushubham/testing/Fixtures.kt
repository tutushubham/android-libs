package io.github.tutushubham.testing

import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import java.time.Instant

/** Fixed instant so tests do not depend on the clock. */
public val testInstant: Instant = Instant.parse("2000-01-01T00:00:00Z")

/** A measurement taken at [testInstant]. */
public fun <T : Any> testMeasurement(
    value: T,
    source: Source = Source.Measured,
): Measurement<T> = Measurement(value, source, testInstant)
