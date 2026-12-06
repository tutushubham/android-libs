package io.github.tutushubham.catalog

import androidx.compose.runtime.Composable
import io.github.tutushubham.model.FeatureId

/** One row per library or screen; a row with [content] opens that screen. */
data class CatalogEntry(
    val id: FeatureId,
    val summary: String,
    val content: (@Composable () -> Unit)? = null,
)

val catalogEntries =
    listOf(
        CatalogEntry(FeatureId("model"), "Shared types. No screen of its own."),
        CatalogEntry(
            FeatureId("designsystem: tokens"),
            "Colour roles, status roles with contrast, type, spacing, shape.",
        ) { TokensScreen() },
        CatalogEntry(
            FeatureId("designsystem: components"),
            "Source label, state card, result card, locked badge, empty state.",
        ) { ComponentsScreen() },
    )
