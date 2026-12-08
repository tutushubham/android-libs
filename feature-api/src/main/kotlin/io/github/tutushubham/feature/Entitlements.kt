package io.github.tutushubham.feature

import io.github.tutushubham.model.FeatureId

/** Whether the user may use a feature. There is no paywall yet, so [AllEnabled] is the only one. */
public fun interface Entitlements {
    public fun isEnabled(feature: FeatureId): Boolean

    public companion object {
        public val AllEnabled: Entitlements = Entitlements { true }
    }
}
