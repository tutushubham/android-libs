package io.github.tutushubham.device

import android.app.ActivityManager
import android.content.Context
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import java.time.Instant

/** RAM as Android reports it. */
public data class MemoryStatus(
    public val totalBytes: Measurement<Long>,
    public val availableBytes: Measurement<Long>,
    public val low: Boolean,
)

public fun interface MemoryReader {
    public fun read(): MemoryStatus
}

/** The [MemoryReader] of this phone. Needs no permission. */
public fun MemoryReader(context: Context): MemoryReader {
    val manager = context.applicationContext.getSystemService(ActivityManager::class.java)
    return MemoryReader {
        val info = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        val now = Instant.now()
        MemoryStatus(
            totalBytes = Measurement(info.totalMem, Source.Reported, now),
            availableBytes = Measurement(info.availMem, Source.Reported, now),
            low = info.lowMemory,
        )
    }
}
