package io.github.tutushubham.catalog

import io.github.tutushubham.model.FeatureId

/** One row per library; each library adds its screen when it is built. */
data class CatalogEntry(
    val id: FeatureId,
    val summary: String,
)

val catalogEntries =
    listOf(
        CatalogEntry(FeatureId("model"), "Shared types. No screen of its own."),
    )
