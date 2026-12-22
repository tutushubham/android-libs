package io.github.tutushubham.testing

import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * An [AccessProvider] whose platform answer the test sets with [granted] or [platformState], seen after
 * [refresh] like a real one. [request] returns false when [opensSettings] is false or the last refreshed state is Unavailable.
 */
public class FakeAccessProvider(
    override val id: AccessId,
    granted: Boolean = false,
) : AccessProvider {
    /** What the platform would answer now. */
    public var platformState: AccessState = if (granted) AccessState.Granted else AccessState.Needed

    /** True when [platformState] is Granted; setting it sets Granted or Needed. */
    public var granted: Boolean
        get() = platformState == AccessState.Granted
        set(value) {
            platformState = if (value) AccessState.Granted else AccessState.Needed
        }

    /** False stands for a device with no settings screen to open. */
    public var opensSettings: Boolean = true

    private val current = MutableStateFlow(platformState)

    override val state: StateFlow<AccessState> = current

    /** How many times the user was sent to grant it. */
    public var requests: Int = 0
        private set

    override fun refresh() {
        current.value = platformState
    }

    override fun request(): Boolean {
        requests++
        return opensSettings && current.value != AccessState.Unavailable
    }
}

/**
 * What every [AccessProvider] must do. Start with the access not granted;
 * [setGranted] changes what the platform answers.
 */
public fun verifyAccessProviderContract(
    provider: AccessProvider,
    setGranted: (Boolean) -> Unit,
) {
    check(provider.state.value == AccessState.Needed) { "Not granted must read Needed, was ${provider.state.value}" }
    check(provider.request()) { "A needed access must have somewhere to send the user" }
    check(provider.state.value == AccessState.Needed) { "request() must not change state, was ${provider.state.value}" }
    setGranted(true)
    check(provider.state.value == AccessState.Needed) { "State must change only on refresh" }
    provider.refresh()
    check(provider.state.value == AccessState.Granted) { "Granted must read Granted, was ${provider.state.value}" }
    setGranted(false)
    provider.refresh()
    check(provider.state.value == AccessState.Needed) { "Revoked must read Needed again, was ${provider.state.value}" }
}
