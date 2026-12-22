package io.github.tutushubham.access

import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The accesses this build of the app can ask for: whatever [providers] it was given. */
public class AccessManager(
    providers: Collection<AccessProvider>,
) {
    private val byId: Map<AccessId, AccessProvider> = providers.associateBy { it.id }

    init {
        require(byId.size == providers.size) { "Two providers share an AccessId: ${providers.map { it.id }}" }
    }

    /** Sorted by [AccessId], so lists do not move between launches. */
    public val providers: List<AccessProvider> = byId.values.sortedBy { it.id }

    /** The state of every provided access. */
    public val states: Flow<Map<AccessId, AccessState>> =
        if (this.providers.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(this.providers.map { it.state }) { states ->
                this.providers
                    .map { it.id }
                    .zip(states)
                    .toMap()
            }
        }

    /** The part of [required] that is not granted, including accesses this build cannot provide. */
    public fun missing(required: Set<AccessId>): Flow<Set<AccessId>> =
        states
            .map { now -> required.filterTo(mutableSetOf()) { now[it] != AccessState.Granted }.toSet() }
            .distinctUntilChanged()

    public fun state(id: AccessId): AccessState = byId[id]?.state?.value ?: AccessState.Unavailable

    public fun request(id: AccessId): Boolean = byId[id]?.request() ?: false

    public fun refresh(): Unit = providers.forEach { it.refresh() }
}
