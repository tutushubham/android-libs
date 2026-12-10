package io.github.tutushubham.feature

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.FeatureId

/** What a feature needs to work: nothing, a permission granted by the user, or elevated mode. */
public enum class Tier { L0, L1, L2 }

/** Whether a Google Play build may contain the feature. Every feature must say. */
public enum class DistributionClass {
    /** Play-safe: ships in every build. */
    PS,

    /** Play-conditional: needs a declaration or review, so a Play build leaves it out until promoted. */
    PC,

    /** Play-problematic: likely rejected, never in a Play build. */
    PP,
}

/** One question and answer on the Help screen. */
public data class HelpEntry(
    @param:StringRes public val question: Int,
    @param:StringRes public val answer: Int,
)

/** A button the feature offers to a home-screen widget. */
public data class WidgetAction(
    public val id: String,
    @param:StringRes public val label: Int,
    @param:DrawableRes public val icon: Int,
)

/**
 * Everything the app shell needs to know about one feature. A feature module implements it and the app
 * collects the entries, so the shell never names a feature and a build without a module simply lacks it.
 * Text and icons are resources of the feature module, so they leave the build with it.
 */
public interface FeatureEntry {
    public val id: FeatureId

    @get:StringRes
    public val title: Int

    @get:DrawableRes
    public val icon: Int

    public val tier: Tier

    public val distributionClass: DistributionClass

    /**
     * The key that opens the feature's first screen. It must be `@Serializable`, as must every key the feature
     * pushes, so the app can keep a restorable back stack with `rememberNavBackStack`.
     */
    public val route: NavKey

    /** Position on the home screen; equal values are ordered by [id]. */
    public val order: Int get() = 0

    public val requiredAccess: Set<AccessId> get() = emptySet()

    public val premiumCapable: Boolean get() = false

    public val help: List<HelpEntry> get() = emptyList()

    public val widgetAction: WidgetAction? get() = null

    /** Registers the feature's destinations, [route] among them; they move with [navigator]. */
    public fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator)

    /** The feature's card on the home screen. */
    @Composable
    public fun HomeCard(onOpen: () -> Unit)
}
