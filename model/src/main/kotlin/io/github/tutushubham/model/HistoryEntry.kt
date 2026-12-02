package io.github.tutushubham.model

import java.time.Instant

/** One local action-log entry. */
public data class HistoryEntry(
    public val feature: FeatureId,
    public val timestamp: Instant,
    public val result: ActionResult,
)
