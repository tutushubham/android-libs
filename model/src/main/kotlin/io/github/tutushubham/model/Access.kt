package io.github.tutushubham.model

/** A special access a feature may need. */
public enum class AccessId { WriteSettings, UsageAccess, Media, AllFiles, Elevated }

/** Current state of one access. */
public enum class AccessState { Granted, Needed, Unavailable, Blocked }
