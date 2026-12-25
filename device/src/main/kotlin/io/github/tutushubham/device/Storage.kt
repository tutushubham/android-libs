package io.github.tutushubham.device

import android.content.Context
import android.os.Environment
import android.os.StatFs
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import java.time.Instant

/** The phone's internal storage as Android reports it. A null means it is not reported; nothing is guessed. */
public data class StorageStatus(
    public val totalBytes: Measurement<Long>?,
    public val availableBytes: Measurement<Long>?,
)

public fun interface StorageReader {
    public fun read(): StorageStatus
}

/**
 * The [StorageReader] of this phone: the volume that holds the apps' data. Needs no permission. The total is
 * that volume's size, which is less than the size the phone is sold with.
 */
public fun StorageReader(context: Context): StorageReader =
    StorageReader {
        val stats = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        storageStatus(stats?.totalBytes, stats?.availableBytes, Instant.now())
    }

// A total of 0 or an available amount outside it is not a reading.
internal fun storageStatus(
    total: Long?,
    available: Long?,
    now: Instant,
): StorageStatus {
    val valid = total != null && total > 0 && available != null && available in 0..total
    return StorageStatus(
        totalBytes = if (valid) Measurement(total!!, Source.Reported, now) else null,
        availableBytes = if (valid) Measurement(available!!, Source.Reported, now) else null,
    )
}
