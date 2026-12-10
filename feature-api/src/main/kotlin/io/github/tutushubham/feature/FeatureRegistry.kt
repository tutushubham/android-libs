package io.github.tutushubham.feature

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.FeatureId

/**
 * The features in this build, in a stable order whatever order they arrive in (a dependency-injection set has
 * none). Two features with the same id, or two widget actions with the same id, are a wiring error.
 */
public class FeatureRegistry(
    entries: Collection<FeatureEntry>,
) {
    public val entries: List<FeatureEntry> = entries.sortedWith(compareBy({ it.order }, { it.id.value }))

    init {
        requireUnique("feature", this.entries.map { it.id.value })
        requireUnique("widget action", this.entries.mapNotNull { it.widgetAction?.id })
    }

    /** Null when this build does not contain the feature. */
    public operator fun get(id: FeatureId): FeatureEntry? = entries.firstOrNull { it.id == id }

    /** Every access some feature needs: what onboarding and the permission screen should offer. */
    public val requiredAccess: Set<AccessId> = this.entries.flatMapTo(linkedSetOf()) { it.requiredAccess }

    public val help: List<HelpEntry> = this.entries.flatMap { it.help }

    public val widgetActions: List<WidgetAction> = this.entries.mapNotNull { it.widgetAction }

    /** Registers every feature's destinations in the app's entry provider; they move with [navigator]. */
    public fun destinations(
        scope: EntryProviderScope<NavKey>,
        navigator: FeatureNavigator,
    ) {
        entries.forEach { entry -> with(entry) { scope.destinations(navigator) } }
    }

    private fun requireUnique(
        what: String,
        ids: List<String>,
    ) {
        val repeated = ids.groupBy { it }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "Duplicate $what id: $repeated" }
    }
}
