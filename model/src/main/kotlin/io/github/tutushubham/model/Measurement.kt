package io.github.tutushubham.model

import java.time.Instant

/** Where a number shown to the user came from. */
public enum class Source { Reported, Measured, Estimate }

/** A value is never carried without its source and the time it was taken. */
public data class Measurement<T : Any>(
    public val value: T,
    public val source: Source,
    public val timestamp: Instant,
)
