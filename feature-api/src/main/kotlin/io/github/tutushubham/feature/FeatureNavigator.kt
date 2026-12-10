package io.github.tutushubham.feature

import androidx.navigation3.runtime.NavKey

/**
 * How a feature's destinations move: open another of the feature's screens, or close the current one.
 * The app owns the back stack; a feature only pushes its own keys.
 *
 * Every key pushed, like [FeatureEntry.route], must be `@Serializable` and not private (the saver finds its
 * serializer by reflection), so the app can keep the back stack
 * with `rememberNavBackStack` and restore it after process death or a configuration change.
 */
public interface FeatureNavigator {
    /** Opens [key] on top of the current screen. */
    public fun push(key: NavKey)

    /** Closes the current screen. Does nothing on the last one: leaving the app is the system's job. */
    public fun back()
}

/** A navigator over the app's [backStack], such as the one `rememberNavBackStack` returns. */
public fun FeatureNavigator(backStack: MutableList<NavKey>): FeatureNavigator =
    object : FeatureNavigator {
        override fun push(key: NavKey) {
            backStack.add(key)
        }

        override fun back() {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        }
    }
