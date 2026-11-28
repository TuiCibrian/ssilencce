/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.playback.extractor

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput

/**
 * Demuxes Monkey's Audio (APE) files, version 3.98 and newer.
 *
 * APE stores a 52-byte descriptor, a 24-byte header, a seek table with one 32-bit file offset per
 * frame and the frame data. FFmpeg's APE decoder expects each packet to start with a little-endian
 * [blocks, skip] pair followed by the raw compressed frame, so this extractor synthesizes that
 * header exactly like libavformat's APE demuxer.
 *
 * Files older than 3.98 use a different header layout (and a bit table instead of byte skips).
 * They are reported as unsupported rather than decoded into noise.
 */
@UnstableApi
class ApeExtractor : Extractor {
    private lateinit var extractorOutput: ExtractorOutput
    private lateinit var trackOutput: TrackOutput

    private var state = STATE_READ_HEADER
    private var currentFrame = 0
    private var totalFrames = 0
    private var blocksPerFrame = 0L
    private var finalFrameBlocks = 0L
    private var sampleRate = 0
    private var channelCount = 0
    private var bitsPerSample = 0
    private var durationUs = C.TIME_UNSET
    private var framePositions = LongArray(0)
    private var frameSizes = IntArray(0)
    private var frameSkips = IntArray(0)
    private var frameBlocks = IntArray(0)
    private var buffer = ByteArray(0)
    private var lastReadFrame = -1
    private var lastReadSize = 0

    override fun sniff(input: ExtractorInput): Boolean {
        val header = ByteArray(ID3_HEADER_SIZE)
        if (!input.peekFully(header, 0, header.size, true)) return false
        if (ExtractorIo.isAscii(header, 0, "MAC ")) {
            input.resetPeekPosition()
            return true
        }
        if (!ExtractorIo.isAscii(header, 0, "ID3")) {
            input.resetPeekPosition()
            return false
        }
        val id3Size = id3Size(header)
        if (id3Size <= 0 || id3Size > MAX_ID3_SIZE) {
            input.resetPeekPosition()
            return false
        }
        val footer = if (header[5].toInt() and 0x10 != 0) ID3_FOOTER_SIZE else 0
        // The peek cursor is already past the 10-byte ID3 header.
        if (!input.advancePeekPosition(id3Size + footer, true)) {
            input.resetPeekPosition()
            return false
        }
        val magic = ByteArray(4)
        val matches = input.peekFully(magic, 0, magic.size, true) && ExtractorIo.isAscii(magic, 0, "MAC ")
        input.resetPeekPosition()
        return matches
    }

    override fun init(output: ExtractorOutput) {
        extractorOutput = output
        trackOutput = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
    }

    override fun seek(
        position: Long,
        timeUs: Long,
    ) {
        if (state == STATE_READ_HEADER || framePositions.isEmpty()) return
        val index = frameIndexForPosition(position)
        currentFrame = index
        lastReadFrame = -1
    }

    override fun release() = Unit

    override fun read(
        input: ExtractorInput,
        seekPosition: PositionHolder,
    ): Int =
        when (state) {
            STATE_READ_HEADER -> {
                readHeader(input)
                state = STATE_READ_DATA
                Extractor.RESULT_CONTINUE
            }

            STATE_READ_DATA -> {
                readData(input, seekPosition)
            }

            else -> {
                Extractor.RESULT_END_OF_INPUT
            }
        }

    private fun readHeader(input: ExtractorInput) {
        val (junkLength, descriptor) = readDescriptor(input)
        if (!ExtractorIo.isAscii(descriptor, 0, "MAC ")) {
            throw ParserException.createForMalformedContainer("Invalid APE descriptor", null)
        }
        val fileVersion = ExtractorIo.u16le(descriptor, 4)
        if (fileVersion < MIN_SUPPORTED_VERSION) {
            throw ParserException.createForUnsupportedContainerFeature(
                "Unsupported APE file version $fileVersion",
            )
        }
        val descriptorLength = ExtractorIo.u32le(descriptor, 8)
        val headerLength = ExtractorIo.u32le(descriptor, 12)
        val seekTableLength = ExtractorIo.u32le(descriptor, 16)
        val wavHeaderLength = ExtractorIo.u32le(descriptor, 20)
        val wavTailLength = ExtractorIo.u32le(descriptor, 32)
        if (descriptorLength < DESCRIPTOR_SIZE || headerLength < HEADER_SIZE) {
            throw ParserException.createForMalformedContainer("Invalid APE header sizes", null)
        }
        skipForward(input, descriptorLength - DESCRIPTOR_SIZE)
        val header = ByteArray(HEADER_SIZE)
        input.readFully(header, 0, header.size)
        val compressionType = ExtractorIo.u16le(header, 0)
        val formatFlags = ExtractorIo.u16le(header, 2)
        blocksPerFrame = ExtractorIo.u32le(header, 4)
        finalFrameBlocks = ExtractorIo.u32le(header, 8)
        totalFrames = ExtractorIo.u32le(header, 12).toInt()
        bitsPerSample = ExtractorIo.u16le(header, 16)
        channelCount = ExtractorIo.u16le(header, 18)
        sampleRate = ExtractorIo.u32le(header, 20).toInt()

        if (totalFrames <= 0 || blocksPerFrame <= 0 || finalFrameBlocks <= 0 ||
            totalFrames > MAX_FRAMES
        ) {
            throw ParserException.createForMalformedContainer("Invalid APE frame counts", null)
        }
        if (sampleRate <= 0 || channelCount <= 0 || channelCount > MAX_CHANNELS ||
            bitsPerSample !in SUPPORTED_BIT_DEPTHS
        ) {
            throw ParserException.createForUnsupportedContainerFeature(
                "Unsupported APE stream: $bitsPerSample bits, $channelCount channels, $sampleRate Hz",
            )
        }
        if (seekTableLength < totalFrames * 4L) {
            throw ParserException.createForMalformedContainer("APE seek table is too short", null)
        }
        val seekTableStart = junkLength + descriptorLength + headerLength
        skipForward(input, seekTableStart - input.position)

        val firstFramePosition = seekTableStart + seekTableLength + wavHeaderLength
        val seekTable = ByteArray(totalFrames * 4)
        input.readFully(seekTable, 0, seekTable.size)
        if (seekTableLength > seekTable.size) {
            skipForward(input, seekTableLength - seekTable.size)
        }
        skipForward(input, wavHeaderLength)

        val positions = LongArray(totalFrames)
        positions[0] = firstFramePosition
        for (i in 1 until totalFrames) {
            positions[i] = junkLength + ExtractorIo.u32le(seekTable, i * 4)
            if (positions[i] <= positions[i - 1]) {
                throw ParserException.createForMalformedContainer("APE seek table is not ordered", null)
            }
        }
        if (positions[0] < firstFramePosition) {
            throw ParserException.createForMalformedContainer("Invalid first APE frame", null)
        }

        val fileLength = input.length
        val lastPosition = positions[totalFrames - 1]
        var lastSize =
            if (fileLength > 0) {
                (fileLength - lastPosition - wavTailLength) and 3L.inv()
            } else {
                finalFrameBlocks * 8
            }
        if (lastSize <= 0) {
            lastSize = finalFrameBlocks * 8
        }

        framePositions = LongArray(totalFrames)
        frameSizes = IntArray(totalFrames)
        frameSkips = IntArray(totalFrames)
        frameBlocks = IntArray(totalFrames)
        var maxPacketSize = 0
        for (i in 0 until totalFrames) {
            val skip = ((positions[i] - positions[0]) and 3).toInt()
            val rawSize = if (i == totalFrames - 1) lastSize else positions[i + 1] - positions[i]
            val alignedSize = ((rawSize + skip + 3) and 3L.inv()).toInt()
            framePositions[i] = positions[i] - skip
            frameSkips[i] = skip
            frameSizes[i] = alignedSize
            frameBlocks[i] = if (i == totalFrames - 1) finalFrameBlocks.toInt() else blocksPerFrame.toInt()
            maxPacketSize = maxOf(maxPacketSize, alignedSize + 8)
        }
        if (maxPacketSize <= 8) {
            throw ParserException.createForMalformedContainer("Empty APE audio data", null)
        }

        val totalSamples = blocksPerFrame * (totalFrames - 1) + finalFrameBlocks
        durationUs = totalSamples * 1_000_000L / sampleRate
        val extraData = ByteArray(APE_EXTRADATA_SIZE)
        extraData[0] = fileVersion.toByte()
        extraData[1] = (fileVersion shr 8).toByte()
        extraData[2] = compressionType.toByte()
        extraData[3] = (compressionType shr 8).toByte()
        extraData[4] = formatFlags.toByte()
        extraData[5] = (formatFlags shr 8).toByte()

        val averageBitrate =
            if (durationUs > 0 && fileLength > 0) {
                (fileLength * 8_000_000L / durationUs).toInt()
            } else {
                Format.NO_VALUE
            }
        val bitDepthParameters =
            byteArrayOf(
                bitsPerSample.toByte(),
                (bitsPerSample ushr 8).toByte(),
                (bitsPerSample ushr 16).toByte(),
                (bitsPerSample ushr 24).toByte(),
            )
        val format =
            Format
                .Builder()
                .setContainerMimeType(ExtraMimeTypes.APE)
                .setSampleMimeType(ExtraMimeTypes.APE)
                .setCodecs(CODEC_NAME)
                .setChannelCount(channelCount)
                .setSampleRate(sampleRate)
                .setAverageBitrate(averageBitrate)
                .setMaxInputSize(maxPacketSize)
                .setInitializationData(listOf(extraData, bitDepthParameters))
                .build()
        extractorOutput.seekMap(ApeSeekMap(framePositions, totalFrames, blocksPerFrame, sampleRate, durationUs))
        trackOutput.format(format)
        trackOutput.durationUs(durationUs)
        buffer = ByteArray(maxPacketSize)
        currentFrame = 0
        lastReadFrame = -1
        lastReadSize = 0
    }

    private fun readData(
        input: ExtractorInput,
        seekPosition: PositionHolder,
    ): Int {
        if (currentFrame >= totalFrames) return Extractor.RESULT_END_OF_INPUT
        val position = framePositions[currentFrame]
        if (input.position < position) {
            skipForward(input, position - input.position)
        }
        val frameSize = frameSizes[currentFrame]
        val packetSize = frameSize + 8
        if (buffer.size < packetSize) buffer = buffer.copyOf(packetSize)
        var overlap = 0
        if (input.position > position) {
            val ahead = input.position - position
            // Consecutive APE packets start at four-byte-aligned positions, so the previous read can
            // already contain up to six alignment bytes of this packet. Reuse them instead of
            // skipping ahead, otherwise every following frame is shifted and fails to decode.
            if (lastReadFrame < 0 || currentFrame != lastReadFrame + 1 || ahead > lastReadSize) {
                seekPosition.position = position
                return Extractor.RESULT_SEEK
            }
            overlap = ahead.toInt()
            System.arraycopy(buffer, 8 + lastReadSize - overlap, buffer, 8, overlap)
        }
        writeIntLe(buffer, 0, frameBlocks[currentFrame])
        writeIntLe(buffer, 4, frameSkips[currentFrame])
        var read = overlap
        while (read < frameSize) {
            val count = input.read(buffer, 8 + read, frameSize - read)
            if (count == C.RESULT_END_OF_INPUT) break
            read += count
        }
        if (read <= overlap) return Extractor.RESULT_END_OF_INPUT
        val sampleSize = read + 8
        trackOutput.sampleData(ParsableByteArray(buffer, sampleSize), sampleSize)
        trackOutput.sampleMetadata(
            frameTimeUs(currentFrame),
            C.BUFFER_FLAG_KEY_FRAME,
            sampleSize,
            0,
            null,
        )
        lastReadFrame = currentFrame
        lastReadSize = read
        currentFrame++
        return Extractor.RESULT_CONTINUE
    }

    private fun frameTimeUs(frame: Int): Long = if (frame <= 0) 0L else frame.toLong() * blocksPerFrame * 1_000_000L / sampleRate

    private fun frameIndexForPosition(position: Long): Int {
        var low = 0
        var high = framePositions.size - 1
        var result = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (framePositions[middle] <= position) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    private fun readDescriptor(input: ExtractorInput): Pair<Long, ByteArray> {
        val leading = ByteArray(ID3_HEADER_SIZE)
        input.readFully(leading, 0, leading.size)
        if (ExtractorIo.isAscii(leading, 0, "MAC ")) {
            val descriptor = ByteArray(DESCRIPTOR_SIZE)
            leading.copyInto(descriptor, 0, 0, leading.size)
            input.readFully(descriptor, leading.size, descriptor.size - leading.size)
            return 0L to descriptor
        }
        if (!ExtractorIo.isAscii(leading, 0, "ID3")) {
            throw ParserException.createForMalformedContainer("Invalid APE leading bytes", null)
        }
        val size = id3Size(leading)
        if (size <= 0 || size > MAX_ID3_SIZE) {
            throw ParserException.createForMalformedContainer("Invalid ID3 tag size", null)
        }
        val footer = if (leading[5].toInt() and 0x10 != 0) ID3_FOOTER_SIZE else 0
        skipForward(input, size.toLong() + footer)
        val descriptor = ByteArray(DESCRIPTOR_SIZE)
        input.readFully(descriptor, 0, descriptor.size)
        return (ID3_HEADER_SIZE + size + footer).toLong() to descriptor
    }

    private fun skipForward(
        input: ExtractorInput,
        bytes: Long,
    ) {
        var remaining = bytes
        while (remaining > 0) {
            val chunk = minOf(remaining, 256L * 1024L).toInt()
            input.skipFully(chunk)
            remaining -= chunk
        }
    }

    private fun writeIntLe(
        target: ByteArray,
        offset: Int,
        value: Int,
    ) {
        target[offset] = value.toByte()
        target[offset + 1] = (value ushr 8).toByte()
        target[offset + 2] = (value ushr 16).toByte()
        target[offset + 3] = (value ushr 24).toByte()
    }

    private fun id3Size(header: ByteArray): Int =
        ((header[6].toInt() and 0x7F) shl 21) or
            ((header[7].toInt() and 0x7F) shl 14) or
            ((header[8].toInt() and 0x7F) shl 7) or
            (header[9].toInt() and 0x7F)

    private class ApeSeekMap(
        private val framePositions: LongArray,
        private val totalFrames: Int,
        private val blocksPerFrame: Long,
        private val sampleRate: Int,
        private val durationUs: Long,
    ) : SeekMap {
        override fun isSeekable(): Boolean = true

        override fun getDurationUs(): Long = durationUs

        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val targetSamples = timeUs.coerceAtLeast(0) * sampleRate / 1_000_000L
            val frame = (targetSamples / blocksPerFrame).coerceIn(0, (totalFrames - 1).toLong()).toInt()
            val actualTimeUs =
                if (frame <= 0) 0L else frame.toLong() * blocksPerFrame * 1_000_000L / sampleRate
            return SeekMap.SeekPoints(SeekPoint(actualTimeUs, framePositions[frame]))
        }
    }

    private companion object {
        const val STATE_READ_HEADER = 0
        const val STATE_READ_DATA = 1

        const val DESCRIPTOR_SIZE = 52
        const val HEADER_SIZE = 24
        const val APE_EXTRADATA_SIZE = 6
        const val ID3_HEADER_SIZE = 10
        const val ID3_FOOTER_SIZE = 10
        const val MAX_ID3_SIZE = 1 shl 20
        const val MAX_FRAMES = 1_000_000
        const val MAX_CHANNELS = 2
        const val MIN_SUPPORTED_VERSION = 3980
        const val CODEC_NAME = "ape"

        val SUPPORTED_BIT_DEPTHS = setOf(8, 16, 24)
    }
}
