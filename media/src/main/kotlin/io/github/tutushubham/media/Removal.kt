package io.github.tutushubham.media

import android.net.Uri
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import java.time.Instant

/** The most items Android takes in one trash or delete request (apps targeting Android 16 and later). */
public const val MAX_ITEMS_PER_REQUEST: Int = 2000

public enum class RemovalKind {
    /** To the phone's trash: restorable, and no space is freed until the trash is emptied. */
    Trash,

    /** Gone at once. */
    Delete,
}

public enum class ChunkStatus {
    /** The user approved and every item was checked to be gone. */
    Removed,

    /** The user said no, or an earlier no stopped the run before this chunk was asked. Nothing in it was removed. */
    Cancelled,

    /**
     * The request could not be made, or items were still there afterwards. After a dialog that threw, later
     * chunks are not asked and are [Failed] too. A request the platform refused to make fails its own chunk
     * only.
     */
    Failed,

    /**
     * What happened to [ChunkOutcome.unknown] cannot be told: they may or may not be gone. Read the library
     * again before saying anything about them.
     */
    Unverified,
}

/** One system request: what was checked to be removed, what was checked not to be, and what is [unknown]. */
public data class ChunkOutcome(
    public val status: ChunkStatus,
    public val removed: List<Uri>,
    public val notRemoved: List<Uri>,
    public val removedBytes: Long,
    public val unknown: List<Uri> = emptyList(),
)

/**
 * What really happened, for the keys [io.github.tutushubham.safety.Safety] let through.
 * [missing] were already gone (or already in the trash) before the user was asked.
 * [rejected] do not name one photo or video in MediaStore and were never sent.
 */
public data class RemovalOutcome(
    public val kind: RemovalKind,
    public val chunks: List<ChunkOutcome> = emptyList(),
    public val missing: List<Uri> = emptyList(),
    public val rejected: List<String> = emptyList(),
) {
    public val removed: List<Uri> get() = chunks.flatMap { it.removed }
    public val unknown: List<Uri> get() = chunks.flatMap { it.unknown }
    public val removedBytes: Long get() = chunks.sumOf { it.removedBytes }
    public val requested: Int get() = chunks.sumOf { it.removed.size + it.notRemoved.size + it.unknown.size } + missing.size + rejected.size

    /** For the history log. Only a permanent delete has a measured size: trashing frees nothing yet. */
    public fun toActionResult(at: Instant): ActionResult {
        val count = removed.size
        val status =
            when {
                chunks.any { it.status == ChunkStatus.Unverified } -> ActionStatus.Unverified
                count > 0 && count == requested -> ActionStatus.Done
                count > 0 -> ActionStatus.Partial
                chunks.isEmpty() -> if (requested == 0) ActionStatus.Cancelled else ActionStatus.Interrupted
                chunks.all { it.status == ChunkStatus.Cancelled } -> ActionStatus.Cancelled
                else -> ActionStatus.Interrupted
            }
        val freed = removedBytes.takeIf { kind == RemovalKind.Delete && it > 0 }
        return ActionResult(status, count, freed?.let { Measurement(it, Source.Reported, at) })
    }
}
