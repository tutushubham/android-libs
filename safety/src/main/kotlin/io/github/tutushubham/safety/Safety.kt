package io.github.tutushubham.safety

import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

/** Says which keys (a package, a path) an action must never touch. */
public fun interface ProtectedList {
    public fun isProtected(key: String): Boolean
}

/** What an action would touch. Made by [Safety.preview]; show [keys] to the user before [confirm]. */
public class Preview internal constructor(
    public val feature: FeatureId,
    public val keys: List<String>,
) {
    private val confirmed = AtomicBoolean(false)

    /**
     * Call this from the user's confirming tap only.
     * Null when there is nothing to act on, or this preview was already confirmed (a second tap).
     */
    public fun confirm(): Confirmation? = if (keys.isNotEmpty() && confirmed.compareAndSet(false, true)) Confirmation(this) else null
}

/** The user's consent to one [Preview]. It runs once. */
public class Confirmation internal constructor(
    internal val preview: Preview,
) {
    internal val used = AtomicBoolean(false)
}

/** The only way to run a destructive or stopping action: preview, confirmation, protected list, history. */
public class Safety(
    private val protectedList: ProtectedList,
    private val history: HistoryStore,
    private val clock: () -> Instant = Instant::now,
) {
    /** Blank and protected keys are dropped, repeats too. */
    public fun preview(
        feature: FeatureId,
        keys: Collection<String>,
    ): Preview = Preview(feature, allowed(keys))

    /**
     * Runs [action] on the confirmed keys that are still not protected, and records the outcome once.
     * Returns null, and does nothing, if this confirmation was already used.
     * [action] must return how it ended; if it throws or is cancelled, that is recorded and passed on.
     */
    public suspend fun execute(
        confirmation: Confirmation,
        action: suspend (List<String>) -> ActionResult,
    ): ActionResult? {
        if (!confirmation.used.compareAndSet(false, true)) return null
        val feature = confirmation.preview.feature
        val keys = allowed(confirmation.preview.keys)
        if (keys.isEmpty()) return ActionResult(ActionStatus.Cancelled, 0).also { record(feature, it) }
        val result =
            try {
                action(keys)
            } catch (cancelled: CancellationException) {
                record(feature, ActionResult(ActionStatus.Cancelled, 0))
                throw cancelled
            } catch (failed: Throwable) {
                record(feature, ActionResult(ActionStatus.Interrupted, 0))
                throw failed
            }
        record(feature, result)
        return result
    }

    private fun allowed(keys: Collection<String>) = keys.filter { it.isNotBlank() && !protectedList.isProtected(it) }.distinct()

    // The action has already happened: a full disk or a cancelled screen must not hide its result.
    private suspend fun record(
        feature: FeatureId,
        result: ActionResult,
    ) = withContext(NonCancellable) {
        try {
            history.add(HistoryEntry(feature, clock(), result))
        } catch (_: Exception) {
        }
    }
}
