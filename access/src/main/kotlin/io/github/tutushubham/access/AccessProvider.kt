package io.github.tutushubham.access

import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.StateFlow

/** One access an app can ask the user for. */
public interface AccessProvider {
    public val id: AccessId

    /** The last state read. The system does not announce changes: call [refresh] when the screen resumes. */
    public val state: StateFlow<AccessState>

    public fun refresh()

    /**
     * Opens the place where the user grants this access. False when nothing could be opened,
     * which includes an [AccessState.Unavailable] access.
     */
    public fun request(): Boolean
}
