package io.github.tutushubham.model

/**
 * Stable identifier of a special access. The constants are the ones these libraries know; an app with another
 * access makes its own, so a `when` over ids needs an `else`. Ids sort by [value].
 */
@JvmInline
public value class AccessId(
    public val value: String,
) : Comparable<AccessId> {
    init {
        require(value.isNotBlank()) { "AccessId must not be blank" }
    }

    override fun compareTo(other: AccessId): Int = value.compareTo(other.value)

    public companion object {
        public val WriteSettings: AccessId = AccessId("WriteSettings")
        public val UsageAccess: AccessId = AccessId("UsageAccess")
        public val Media: AccessId = AccessId("Media")
        public val AllFiles: AccessId = AccessId("AllFiles")
        public val Elevated: AccessId = AccessId("Elevated")
    }
}

/** Current state of one access. */
public enum class AccessState { Granted, Needed, Unavailable, Blocked }
