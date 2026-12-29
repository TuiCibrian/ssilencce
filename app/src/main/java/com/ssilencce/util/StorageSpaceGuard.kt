package com.ssilencce.util

import java.io.File
import java.io.IOException

/**
 * Thrown when a backup archive or restored file cannot be written to its destination because
 * the target volume does not have enough free space. Callers map it to a dedicated no-space
 * message instead of a generic failure.
 */
class InsufficientFreeSpaceException(
    message: String,
) : IOException(message)

/**
 * Best-effort free-space checks for backup writes/restores. SAF providers do not expose free
 * space for document URIs, so callers only call this for destinations backed by a [File].
 */
object StorageSpaceGuard {
    const val CHECK_INTERVAL_BYTES = 1L * 1024 * 1024
    private const val RESERVED_FREE_BYTES = 64L * 1024

    /**
     * Ensures [directory] exists and has at least [requiredBytes] plus a small filesystem
     * reserve available. A zero [requiredBytes] checks that the volume is not already full.
     */
    fun requireFreeSpace(
        directory: File,
        requiredBytes: Long = 0L,
    ) {
        if (!directory.isDirectory && !directory.mkdirs() && !directory.isDirectory) return
        val needed = requiredBytes.coerceAtLeast(0L) + RESERVED_FREE_BYTES
        val available = directory.usableSpace
        if (available < needed) {
            throw InsufficientFreeSpaceException(
                "Not enough free space in ${directory.absolutePath}: need $needed bytes, available $available",
            )
        }
    }
}
