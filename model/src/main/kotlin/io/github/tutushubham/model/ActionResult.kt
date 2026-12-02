package io.github.tutushubham.model

/** How an action ended. */
public enum class ActionStatus { Done, Partial, Interrupted, Cancelled, Undone }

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
