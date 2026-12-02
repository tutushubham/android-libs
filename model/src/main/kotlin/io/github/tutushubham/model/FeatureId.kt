package io.github.tutushubham.model

/** Stable identifier of a feature, chosen by the consuming app. */
@JvmInline
public value class FeatureId(
    public val value: String,
) {
    init {
        require(value.isNotBlank()) { "FeatureId must not be blank" }
    }
}
