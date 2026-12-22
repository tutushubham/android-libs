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
     * Starts the request: opens a settings page, or calls a launcher the provider was given (for a runtime
     * permission or an asynchronous grant, the host Activity supplies that function when it creates the provider).
     * True means only that the request was started, never that it was granted: it does not change [state].
     * Read the answer from [state] after [refresh]. False when nothing could be started, which includes an
     * [AccessState.Unavailable] access.
     */
    public fun request(): Boolean
}
