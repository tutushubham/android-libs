package io.github.tutushubham.disclosure

import io.github.tutushubham.access.AccessProvider

/**
 * Every word of a disclosure, from the app. [body] says what is accessed, why and how it is used (Play's prominent
 * disclosure). [settingsNote] and [settingsLabel] replace the request when the system will no longer show a prompt:
 * the note says why, the button opens App Info.
 */
public data class DisclosureText(
    val title: String,
    val body: String,
    val acceptLabel: String,
    val declineLabel: String,
    val settingsNote: String,
    val settingsLabel: String,
)

/** How a disclosure ended. Exactly one is delivered per [DisclosureRequester.launch]. */
public enum class DisclosureResult {
    /** Granted, either already or after the request. */
    Granted,

    /** The user declined or dismissed the disclosure. Nothing was requested. */
    Declined,

    /** Requested and refused, or the access cannot be granted in this build. */
    Denied,

    /** Refused for good: the system shows no prompt. The next launch offers App Info instead. */
    PermanentlyDenied,
}

/** One access to disclose. Several accesses take one requester each, chained in `onResult`. */
public sealed interface DisclosureTarget {
    /** Runtime permissions asked together as one access; granted only when all of them are. */
    public data class Runtime(
        val permissions: List<String>,
    ) : DisclosureTarget {
        init {
            require(permissions.isNotEmpty()) { "No permission to request" }
        }
    }

    /** A special access granted in system settings, such as `usageAccess(context)`. */
    public data class Special(
        val provider: AccessProvider,
    ) : DisclosureTarget
}

/** Starts a disclosure flow. */
public fun interface DisclosureRequester {
    /**
     * Shows the disclosure unless the access is already granted (then [DisclosureResult.Granted] at once, nothing
     * shown) or cannot be granted ([DisclosureResult.Denied]). Ignored while a flow is running.
     */
    public fun launch()
}
