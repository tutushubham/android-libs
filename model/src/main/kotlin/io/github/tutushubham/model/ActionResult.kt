package io.github.tutushubham.model

/**
 * How an action ended. [Unverified]: what it did could not be checked, so it may have done more than the count
 * says. Never read it as nothing done.
 */
public enum class ActionStatus { Done, Partial, Interrupted, Cancelled, Undone, Unverified }

/** Outcome of an action; a null [measured] means there was no measurable change. */
public data class ActionResult(
    public val status: ActionStatus,
    public val count: Int,
    public val measured: Measurement<Long>? = null,
) {
    init {
        require(count >= 0) { "count must not be negative" }
    }
}
