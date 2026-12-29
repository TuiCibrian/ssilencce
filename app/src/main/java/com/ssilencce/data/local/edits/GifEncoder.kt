package com.ssilencce.data.local.edits

import java.io.FilterOutputStream
import java.io.IOException
import java.io.OutputStream

/** Thrown when an encoded GIF would exceed the caller's byte limit. */
class GifTooLargeException(
    message: String = "The GIF exceeds the size limit",
) : IOException(message)

/**
 * Minimal GIF89a encoder used by the edit exporter.
 *
 * Every frame is written with its own median-cut 256-colour local palette and LZW-compressed
 * indices, so memory stays bounded to one frame and the loop plays indefinitely. The encoder is
 * deliberately small (no dependency) and safe to run on a background thread.
 */
class GifEncoder(
    output: OutputStream,
    val width: Int,
    val height: Int,
    private val maxBytes: Long = Long.MAX_VALUE,
) {
    private val sink = CountingOutputStream(output)
    private var started = false
    private var finished = false

    var framesWritten: Int = 0
        private set

    val bytesWritten: Long
        get() = sink.count

    fun start() {
        check(!started) { "The GIF has already been started" }
        started = true
        writeAscii("GIF89a")
        writeShort(width)
        writeShort(height)
        // Global colour table, 256 entries, first index used as the background.
        write(0x80 or 0x07)
        write(0x00)
        write(0x00)
        repeat(256) { value ->
            write(value)
            write(value)
            write(value)
        }
        // Netscape 2.0 looping extension, loop forever.
        write(0x21)
        write(0xFF)
        write(NETSCAPE_BLOCK_SIZE)
        writeAscii("NETSCAPE2.0")
        write(0x03)
        write(0x01)
        writeShort(0)
        write(0x00)
    }

    /**
     * Quantizes and writes one ARGB frame. The alpha channel is ignored because every exported
     * edit card is opaque.
     */
    fun writeFrame(
        pixels: IntArray,
        delayCentiseconds: Int,
    ) {
        check(started && !finished) { "The GIF is not writable" }
        require(pixels.size == width * height) { "The frame must match the GIF size" }
        ensureWithinLimit()
        val frame = quantize(pixels)

        // Graphic control extension: disposal method 1 (leave in place), no transparency.
        write(0x21)
        write(0xF9)
        write(0x04)
        write(0x04)
        writeShort(delayCentiseconds.coerceAtLeast(MIN_DELAY_CENTISECONDS))
        write(0x00)
        write(0x00)

        // Image descriptor with a 256-entry local colour table.
        write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        write(0x80 or 0x07)
        for (index in 0 until PALETTE_SIZE) {
            val color = frame.palette[index]
            write((color shr 16) and 0xFF)
            write((color shr 8) and 0xFF)
            write(color and 0xFF)
        }

        write(LZW_MIN_CODE_SIZE)
        val blocks = GifBlockWriter(sink)
        val bits = LsbBitWriter(blocks)
        LzwEncoder(bits).encode(frame.indices)
        bits.flush()
        blocks.finish()
        framesWritten++
        ensureWithinLimit()
    }

    fun finish() {
        check(started && !finished) { "The GIF was not started" }
        finished = true
        write(0x3B)
        if (sink.count > maxBytes) {
            throw GifTooLargeException()
        }
        sink.flush()
    }

    private fun ensureWithinLimit() {
        if (sink.count > maxBytes) {
            throw GifTooLargeException()
        }
    }

    private fun quantize(pixels: IntArray): QuantizedFrame {
        val histogram = IntArray(HISTOGRAM_SIZE)
        for (pixel in pixels) {
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF
            histogram[bucketIndex(red shr 3, green shr 3, blue shr 3)]++
        }
        val colors = ArrayList<Int>()
        for (index in histogram.indices) {
            if (histogram[index] > 0) {
                colors.add(index)
            }
        }
        val boxes = medianCut(colors, histogram)
        val palette = IntArray(PALETTE_SIZE)
        val boxCount = boxes.size.coerceAtMost(PALETTE_SIZE)
        for (index in 0 until boxCount) {
            palette[index] = boxes[index].averageColor(histogram)
        }

        val cache = IntArray(HISTOGRAM_SIZE) { -1 }
        val indices = ByteArray(pixels.size)
        for (index in pixels.indices) {
            val pixel = pixels[index]
            val bucket =
                bucketIndex(
                    ((pixel shr 16) and 0xFF) shr 3,
                    ((pixel shr 8) and 0xFF) shr 3,
                    (pixel and 0xFF) shr 3,
                )
            var paletteIndex = cache[bucket]
            if (paletteIndex < 0) {
                paletteIndex = nearestPaletteIndex(bucket, palette, boxCount)
                cache[bucket] = paletteIndex
            }
            indices[index] = paletteIndex.toByte()
        }
        return QuantizedFrame(palette, indices)
    }

    private fun medianCut(
        colors: List<Int>,
        histogram: IntArray,
    ): List<ColorBox> {
        if (colors.isEmpty()) {
            return listOf(ColorBox(IntArray(0), 0, 0, 0, 0, 0, 0, 0))
        }
        val boxes = ArrayList<ColorBox>()
        boxes.add(ColorBox(colors.toIntArray(), histogram))
        while (boxes.size < PALETTE_SIZE) {
            var splitIndex = -1
            var splitScore = 0L
            for (index in boxes.indices) {
                val score = boxes[index].splitScore(histogram)
                if (score > splitScore) {
                    splitScore = score
                    splitIndex = index
                }
            }
            if (splitIndex < 0) break
            val box = boxes[splitIndex]
            val split = box.split(histogram) ?: break
            boxes[splitIndex] = split.first
            boxes.add(split.second)
        }
        return boxes
    }

    private fun nearestPaletteIndex(
        bucket: Int,
        palette: IntArray,
        paletteCount: Int,
    ): Int {
        val red = expand((bucket shr 10) and 0x1F)
        val green = expand((bucket shr 5) and 0x1F)
        val blue = expand(bucket and 0x1F)
        var best = 0
        var bestDistance = Int.MAX_VALUE
        for (index in 0 until paletteCount) {
            val color = palette[index]
            val dr = red - ((color shr 16) and 0xFF)
            val dg = green - ((color shr 8) and 0xFF)
            val db = blue - (color and 0xFF)
            val distance = dr * dr + dg * dg + db * db
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
                if (distance == 0) break
            }
        }
        return best
    }

    private fun writeAscii(value: String) {
        for (character in value) {
            write(character.code)
        }
    }

    private fun writeShort(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }

    private fun write(value: Int) {
        sink.write(value)
    }

    private class QuantizedFrame(
        val palette: IntArray,
        val indices: ByteArray,
    )

    /**
     * A set of quantized colour buckets. The palette entry is the weighted average of its
     * buckets. Splitting sorts the buckets of the widest channel and cuts at the weighted median.
     */
    private class ColorBox(
        private val buckets: IntArray,
        private val count: Long,
        private val redMin: Int,
        private val redMax: Int,
        private val greenMin: Int,
        private val greenMax: Int,
        private val blueMin: Int,
        private val blueMax: Int,
    ) {
        constructor(
            buckets: IntArray,
            histogram: IntArray,
        ) : this(
            buckets = buckets,
            count = buckets.sumOf { histogram[it].toLong() },
            redMin = buckets.minOfOrNull { (it shr 10) and 0x1F } ?: 0,
            redMax = buckets.maxOfOrNull { (it shr 10) and 0x1F } ?: 0,
            greenMin = buckets.minOfOrNull { (it shr 5) and 0x1F } ?: 0,
            greenMax = buckets.maxOfOrNull { (it shr 5) and 0x1F } ?: 0,
            blueMin = buckets.minOfOrNull { it and 0x1F } ?: 0,
            blueMax = buckets.maxOfOrNull { it and 0x1F } ?: 0,
        )

        fun splitScore(histogram: IntArray): Long {
            if (buckets.size < 2) return 0L
            val largestRange = maxOf(redMax - redMin, greenMax - greenMin, blueMax - blueMin)
            return count * (largestRange + 1L)
        }

        fun averageColor(histogram: IntArray): Int {
            if (count <= 0L) return 0
            var red = 0L
            var green = 0L
            var blue = 0L
            for (bucket in buckets) {
                val weight = histogram[bucket].toLong()
                red += expand((bucket shr 10) and 0x1F) * weight
                green += expand((bucket shr 5) and 0x1F) * weight
                blue += expand(bucket and 0x1F) * weight
            }
            return (0xFF shl 24) or
                ((red / count).toInt().coerceIn(0, 255) shl 16) or
                ((green / count).toInt().coerceIn(0, 255) shl 8) or
                (blue / count).toInt().coerceIn(0, 255)
        }

        /** Returns the two halves or null when this box cannot be split. */
        fun split(histogram: IntArray): Pair<ColorBox, ColorBox>? {
            if (buckets.size < 2) return null
            val redRange = redMax - redMin
            val greenRange = greenMax - greenMin
            val blueRange = blueMax - blueMin
            val channel =
                when {
                    redRange >= greenRange && redRange >= blueRange -> 0
                    greenRange >= blueRange -> 1
                    else -> 2
                }
            val sorted =
                buckets
                    .sortedBy { bucket ->
                        when (channel) {
                            0 -> (bucket shr 10) and 0x1F
                            1 -> (bucket shr 5) and 0x1F
                            else -> bucket and 0x1F
                        }
                    }.toIntArray()
            val half = count / 2L
            var running = 0L
            var splitAt = 0
            for (index in sorted.indices) {
                running += histogram[sorted[index]]
                if (running >= half && index < sorted.lastIndex) {
                    splitAt = index + 1
                    break
                }
            }
            if (splitAt <= 0 || splitAt >= sorted.size) {
                splitAt = sorted.size / 2
            }
            if (splitAt <= 0 || splitAt >= sorted.size) return null
            val first = sorted.copyOfRange(0, splitAt)
            val second = sorted.copyOfRange(splitAt, sorted.size)
            return ColorBox(first, histogram) to ColorBox(second, histogram)
        }
    }

    private class CountingOutputStream(
        output: OutputStream,
    ) : FilterOutputStream(output) {
        var count: Long = 0L
            private set

        override fun write(value: Int) {
            out.write(value)
            count++
        }

        override fun write(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ) {
            out.write(buffer, offset, length)
            count += length
        }
    }

    /** Splits the LZW stream into GIF data sub-blocks of at most 255 bytes. */
    private class GifBlockWriter(
        private val output: OutputStream,
    ) {
        private val buffer = ByteArray(MAX_BLOCK_SIZE)
        private var size = 0

        fun write(value: Int) {
            buffer[size++] = value.toByte()
            if (size == MAX_BLOCK_SIZE) {
                flushBlock()
            }
        }

        fun finish() {
            if (size > 0) {
                flushBlock()
            }
            output.write(0x00)
        }

        private fun flushBlock() {
            output.write(size)
            output.write(buffer, 0, size)
            size = 0
        }
    }

    /** Writes codes least-significant-bit first, as GIF LZW requires. */
    private class LsbBitWriter(
        private val output: GifBlockWriter,
    ) {
        private var accumulator = 0
        private var bitCount = 0

        fun write(
            value: Int,
            bitLength: Int,
        ) {
            accumulator = accumulator or (value shl bitCount)
            bitCount += bitLength
            while (bitCount >= 8) {
                output.write(accumulator and 0xFF)
                accumulator = accumulator ushr 8
                bitCount -= 8
            }
        }

        fun flush() {
            if (bitCount > 0) {
                output.write(accumulator and 0xFF)
                accumulator = 0
                bitCount = 0
            }
        }
    }

    private class LzwEncoder(
        private val bits: LsbBitWriter,
    ) {
        fun encode(indices: ByteArray) {
            var codeSize = LZW_MIN_CODE_SIZE + 1
            var nextCode = FIRST_FREE_CODE
            val dictionary = HashMap<Int, Int>(DICTIONARY_CAPACITY)
            bits.write(CLEAR_CODE, codeSize)
            if (indices.isEmpty()) {
                bits.write(END_CODE, codeSize)
                return
            }
            var prefix = indices[0].toInt() and 0xFF
            for (index in 1 until indices.size) {
                val next = indices[index].toInt() and 0xFF
                val key = (prefix shl 8) or next
                val known = dictionary[key]
                if (known != null) {
                    prefix = known
                } else {
                    bits.write(prefix, codeSize)
                    if (nextCode > (1 shl codeSize) - 1 && codeSize < MAX_CODE_SIZE) {
                        codeSize++
                    }
                    if (nextCode < MAX_CODE) {
                        dictionary[key] = nextCode
                        nextCode++
                    } else {
                        bits.write(CLEAR_CODE, codeSize)
                        dictionary.clear()
                        codeSize = LZW_MIN_CODE_SIZE + 1
                        nextCode = FIRST_FREE_CODE
                    }
                    prefix = next
                }
            }
            bits.write(prefix, codeSize)
            if (nextCode > (1 shl codeSize) - 1 && codeSize < MAX_CODE_SIZE) {
                codeSize++
            }
            bits.write(END_CODE, codeSize)
        }
    }

    private companion object {
        const val PALETTE_SIZE = 256
        const val HISTOGRAM_SIZE = 32 * 32 * 32
        const val NETSCAPE_BLOCK_SIZE = 11
        const val LZW_MIN_CODE_SIZE = 8
        const val FIRST_FREE_CODE = 258
        const val CLEAR_CODE = 256
        const val END_CODE = 257
        const val MAX_CODE = 4096
        const val MAX_CODE_SIZE = 12
        const val DICTIONARY_CAPACITY = 5003
        const val MAX_BLOCK_SIZE = 255
        const val MIN_DELAY_CENTISECONDS = 2

        fun bucketIndex(
            red: Int,
            green: Int,
            blue: Int,
        ): Int = (red shl 10) or (green shl 5) or blue

        fun expand(value: Int): Int = (value shl 3) or (value shr 2)
    }
}
