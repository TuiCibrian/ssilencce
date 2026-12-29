package com.ssilencce.data.local.video

import android.util.Log
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream

/**
 * Bounded-memory metadata preflight for GIF clips.
 *
 * The view decodes GIFs at full source resolution (no target size or sample-size downscale), so a
 * small compressed GIF with a huge logical screen, many large frames or a huge extension stream
 * could still ask the platform decoder for an unbounded allocation. This walks only the GIF
 * structure (header, logical screen, frame descriptors, extension and data block lengths) on IO
 * before any pixel decode or import, rejecting clips outside fixed decoder-retention budgets
 * instead of downsizing them.
 *
 * Decoder peaks the budgets keep bounded:
 * - API 28+ `AnimatedImageDrawable`/`SkAnimatedImage` retains up to three N32 frame bitmaps, so
 *   the per-frame cap bounds that retention to 3 x 16 MiB at the 4M-pixel frame cap.
 * - API 26-27 `Movie`/`DGifSlurp` keeps one uncompressed 1-byte-per-pixel raster per frame for the
 *   whole animation plus two logical-screen N32 bitmaps on first draw, so the cumulative cap
 *   bounds the retained rasters to 32 MiB and the two bitmaps to 32 MiB at the frame cap.
 * - giflib allocates one extension sub-block record (and reallocs the array) per sub-block, so
 *   total extension records, sub-blocks and payload bytes are capped to tiny values; valid
 *   graphic-control/comment/application extensions stay far below that.
 */
object GifPreflight {
    /** Maximum accepted width or height of the logical screen and each frame. */
    const val MAX_SIDE_PX = 4096

    /**
     * Maximum decoded N32 frame size: 4,194,304 pixels = 16 MiB ARGB_8888 (1920x1080 and
     * 2560x1440 fit; 3 retained frames stay within 48 MiB on API 28+).
     */
    const val MAX_FRAME_PIXELS = 4_194_304L

    /** Maximum accepted animation frame count. */
    const val MAX_FRAMES = 600

    /**
     * Cumulative frame pixels (frames x logical screen, since frame rects must fit the logical
     * screen): 32M pixels = 32 MiB of legacy DGifSlurp 1-byte-per-pixel rasters and at most 32 MiB
     * for the two logical-screen N32 bitmaps on API 26-27.
     */
    const val MAX_TOTAL_FRAME_PIXELS = 33_554_432L

    /** Maximum accepted extension blocks (0x21 records) in one GIF. */
    const val MAX_EXTENSION_BLOCKS = 1024

    /** Maximum accepted extension data sub-blocks in one GIF. */
    const val MAX_EXTENSION_SUB_BLOCKS = 1024

    /** Maximum total extension payload bytes: 1 MiB. */
    const val MAX_EXTENSION_BYTES = 1_048_576L

    private const val MAX_CACHE_ENTRIES = 32
    private const val TAG = "GifPreflight"

    sealed interface Check {
        data class Safe(
            val width: Int,
            val height: Int,
            val frames: Int,
            val totalFramePixels: Long,
        ) : Check

        data class Unsafe(
            val reason: String,
        ) : Check
    }

    private data class CacheKey(
        val path: String,
        val length: Long,
        val modified: Long,
    )

    private class ExtensionBudget {
        var records = 0
        var subBlocks = 0
        var payloadBytes = 0L
    }

    private enum class SubBlockOutcome {
        Complete,
        Truncated,
        BudgetExceeded,
    }

    private val cache =
        object : LinkedHashMap<CacheKey, Check>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, Check>?): Boolean = size > MAX_CACHE_ENTRIES
        }

    fun isSafe(file: File): Boolean = check(file) is Check.Safe

    fun check(file: File): Check {
        val key =
            CacheKey(
                path = file.absolutePath,
                length = file.length(),
                modified = file.lastModified(),
            )
        synchronized(cache) { cache[key]?.let { return it } }
        val result = parse(file)
        synchronized(cache) { cache[key] = result }
        if (result is Check.Unsafe) {
            Log.w(TAG, "Rejecting unsafe GIF ${file.name}: ${result.reason}")
        }
        return result
    }

    private fun parse(file: File): Check {
        if (!file.isFile || file.length() <= 0L) return Check.Unsafe("missing or empty file")
        return try {
            BufferedInputStream(file.inputStream(), BUFFER_BYTES).use(::parseStream)
        } catch (error: Throwable) {
            Check.Unsafe("could not parse GIF: ${error.javaClass.simpleName}")
        }
    }

    private fun parseStream(input: InputStream): Check {
        val header = ByteArray(6)
        if (!readFully(input, header)) return Check.Unsafe("truncated header")
        val signature = String(header, Charsets.US_ASCII)
        if (signature != "GIF87a" && signature != "GIF89a") return Check.Unsafe("invalid signature")
        val logicalWidth = readU16(input) ?: return Check.Unsafe("truncated logical screen")
        val logicalHeight = readU16(input) ?: return Check.Unsafe("truncated logical screen")
        if (logicalWidth <= 0 || logicalHeight <= 0) return Check.Unsafe("empty logical screen")
        if (logicalWidth > MAX_SIDE_PX || logicalHeight > MAX_SIDE_PX) {
            return Check.Unsafe("logical screen ${logicalWidth}x$logicalHeight exceeds ${MAX_SIDE_PX}px side budget")
        }
        val logicalPixels = logicalWidth.toLong() * logicalHeight.toLong()
        if (logicalPixels > MAX_FRAME_PIXELS) {
            return Check.Unsafe("logical screen ${logicalWidth}x$logicalHeight exceeds frame pixel budget")
        }
        val packed = input.read()
        if (packed < 0) return Check.Unsafe("truncated logical screen")
        if (!skipFully(input, 2L)) return Check.Unsafe("truncated logical screen")
        if ((packed and 0x80) != 0) {
            val globalColorTableBytes = 3L * (1L shl ((packed and 0x07) + 1))
            if (!skipFully(input, globalColorTableBytes)) return Check.Unsafe("truncated global color table")
        }

        var frames = 0
        var totalFramePixels = 0L
        val extensionBudget = ExtensionBudget()
        while (true) {
            val introducer = input.read()
            if (introducer < 0) return Check.Unsafe("missing GIF trailer")
            when (introducer) {
                BLOCK_EXTENSION -> {
                    extensionBudget.records++
                    if (extensionBudget.records > MAX_EXTENSION_BLOCKS) {
                        return Check.Unsafe("extension block count exceeds $MAX_EXTENSION_BLOCKS")
                    }
                    if (input.read() < 0) return Check.Unsafe("truncated extension")
                    when (skipExtensionSubBlocks(input, extensionBudget)) {
                        SubBlockOutcome.Complete -> {
                            Unit
                        }

                        SubBlockOutcome.Truncated -> {
                            return Check.Unsafe("truncated extension data")
                        }

                        SubBlockOutcome.BudgetExceeded -> {
                            return Check.Unsafe(
                                "extension data exceeds $MAX_EXTENSION_SUB_BLOCKS sub-blocks or $MAX_EXTENSION_BYTES bytes",
                            )
                        }
                    }
                }

                BLOCK_IMAGE_DESCRIPTOR -> {
                    frames++
                    if (frames > MAX_FRAMES) return Check.Unsafe("frame count exceeds $MAX_FRAMES")
                    val left = readU16(input) ?: return Check.Unsafe("truncated image descriptor")
                    val top = readU16(input) ?: return Check.Unsafe("truncated image descriptor")
                    val frameWidth = readU16(input) ?: return Check.Unsafe("truncated image descriptor")
                    val frameHeight = readU16(input) ?: return Check.Unsafe("truncated image descriptor")
                    val framePacked = input.read()
                    if (framePacked < 0) return Check.Unsafe("truncated image descriptor")
                    if (frameWidth <= 0 || frameHeight <= 0) return Check.Unsafe("empty frame")
                    if (frameWidth > MAX_SIDE_PX || frameHeight > MAX_SIDE_PX) {
                        return Check.Unsafe("frame ${frameWidth}x$frameHeight exceeds ${MAX_SIDE_PX}px side budget")
                    }
                    val framePixels = frameWidth.toLong() * frameHeight.toLong()
                    if (framePixels > MAX_FRAME_PIXELS) {
                        return Check.Unsafe("frame ${frameWidth}x$frameHeight exceeds frame pixel budget")
                    }
                    // A frame positioned partly outside the logical screen still decodes into
                    // a logical-screen-sized surface; bound both allocations conservatively.
                    if (left.toLong() + frameWidth > logicalWidth.toLong() ||
                        top.toLong() + frameHeight > logicalHeight.toLong()
                    ) {
                        return Check.Unsafe("frame rectangle outside logical screen")
                    }
                    if ((framePacked and 0x80) != 0) {
                        val localColorTableBytes = 3L * (1L shl ((framePacked and 0x07) + 1))
                        if (!skipFully(input, localColorTableBytes)) return Check.Unsafe("truncated local color table")
                    }
                    val lzwMinCodeSize = input.read()
                    if (lzwMinCodeSize < 0) return Check.Unsafe("truncated image data")
                    if (lzwMinCodeSize !in 1..11) return Check.Unsafe("invalid LZW code size $lzwMinCodeSize")
                    if (!skipSubBlocks(input)) return Check.Unsafe("truncated image data")
                    totalFramePixels += maxOf(logicalPixels, framePixels)
                    if (totalFramePixels > MAX_TOTAL_FRAME_PIXELS) {
                        return Check.Unsafe("cumulative frame budget exceeded after $frames frame(s)")
                    }
                }

                BLOCK_TRAILER -> {
                    if (frames == 0) return Check.Unsafe("no frames")
                    return Check.Safe(logicalWidth, logicalHeight, frames, totalFramePixels)
                }

                else -> {
                    return Check.Unsafe("unexpected GIF block 0x${introducer.toString(16)}")
                }
            }
        }
    }

    private fun readFully(
        input: InputStream,
        target: ByteArray,
    ): Boolean {
        var offset = 0
        while (offset < target.size) {
            val read = input.read(target, offset, target.size - offset)
            if (read < 0) return false
            offset += read
        }
        return true
    }

    private fun readU16(input: InputStream): Int? {
        val low = input.read()
        val high = input.read()
        if (low < 0 || high < 0) return null
        return low or (high shl 8)
    }

    /** Skips a chain of GIF data sub-blocks; returns false on EOF before the 0-length terminator. */
    private fun skipSubBlocks(input: InputStream): Boolean {
        while (true) {
            val length = input.read()
            if (length < 0) return false
            if (length == 0) return true
            if (!skipFully(input, length.toLong())) return false
        }
    }

    /**
     * Skips extension data sub-blocks under the tiny extension budget so a crafted extension
     * stream cannot make giflib allocate/quadratically grow one record per sub-block on API 26-27.
     */
    private fun skipExtensionSubBlocks(
        input: InputStream,
        budget: ExtensionBudget,
    ): SubBlockOutcome {
        while (true) {
            val length = input.read()
            if (length < 0) return SubBlockOutcome.Truncated
            if (length == 0) return SubBlockOutcome.Complete
            budget.subBlocks++
            budget.payloadBytes += length.toLong()
            if (budget.subBlocks > MAX_EXTENSION_SUB_BLOCKS ||
                budget.payloadBytes > MAX_EXTENSION_BYTES
            ) {
                return SubBlockOutcome.BudgetExceeded
            }
            if (!skipFully(input, length.toLong())) return SubBlockOutcome.Truncated
        }
    }

    private fun skipFully(
        input: InputStream,
        count: Long,
    ): Boolean {
        var remaining = count
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
                continue
            }
            if (input.read() < 0) return false
            remaining--
        }
        return true
    }

    private const val BLOCK_EXTENSION = 0x21
    private const val BLOCK_IMAGE_DESCRIPTOR = 0x2C
    private const val BLOCK_TRAILER = 0x3B
    private const val BUFFER_BYTES = 16 * 1024
}
