package io.github.tutushubham.feature

import androidx.navigation3.runtime.NavKey

/**
 * How a feature's destinations move: open another of the feature's screens, or close the current one.
 * The app owns the back stack.
 *
 * Contract for a feature:
 * - Push only keys the feature registers in its own [FeatureEntry.destinations]. The shell cannot draw any
 *   other key: its entry provider throws when that key reaches the top of the back stack.
 * - Every key pushed, like [FeatureEntry.route], must be `@Serializable` and not private (the saver finds its
 *   serializer by reflection), so the app can keep the back stack with `rememberNavBackStack` and restore it
 *   after process death or a configuration change.
 * - [back] pops whatever is on top, which is not necessarily the feature's own screen.
 */
public interface FeatureNavigator {
    /**
     * Opens [key] on top of the current screen. Does nothing when an equal key is already on top,
     * so a double tap opens one screen. The same class with other arguments is another key.
     */
    public fun push(key: NavKey)

    /** Pops the top of the back stack, whoever owns it. Does nothing on the last key: leaving the app is the system's job. */
    public fun back()
}

/** A navigator over the app's [backStack], such as the one `rememberNavBackStack` returns. */
public fun FeatureNavigator(backStack: MutableList<NavKey>): FeatureNavigator =
    object : FeatureNavigator {
        override fun push(key: NavKey) {
            if (backStack.lastOrNull() != key) backStack.add(key)
        }

        override fun back() {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        }
    }
