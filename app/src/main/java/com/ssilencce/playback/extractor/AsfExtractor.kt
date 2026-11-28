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
 * Demuxes ASF/WMA files (WMA v1, v2 and Pro).
 *
 * The ASF header is a sequence of GUID-sized objects; the audio stream properties carry a
 * WAVEFORMATEX (or WAVEFORMATEXTENSIBLE) whose codec-specific bytes become FFmpeg extradata. The
 * data object is a sequence of fixed-size packets whose payloads hold WMA frames. This extractor
 * concatenates the audio payloads, cuts them back into `block_align` codec frames and builds a
 * packet-level seek table while scanning the data object once.
 */
@UnstableApi
class AsfExtractor : Extractor {
    private lateinit var extractorOutput: ExtractorOutput
    private lateinit var trackOutput: TrackOutput

    private var state = STATE_READ_HEADER
    private var dataStart = 0L
    private var dataEnd = Long.MAX_VALUE
    private var minPacketSize = 0
    private var maxPacketSize = 0
    private var playDurationNs = 0L
    private var prerollMs = 0L

    private var audioStreamNumber = -1
    private var unsupportedAudioCodecTag = 0
    private var codecName = ""
    private var blockAlign = 0
    private var bitsPerCodedSample = 0
    private var channelCount = 0
    private var sampleRate = 0
    private var averageBitrate = 0
    private var codecInitializationData = ByteArray(0)
    private var frameSamples = 0
    private var frameDurationUs = 0L

    private var packetPositions = LongArray(0)
    private var packetTimesUs = LongArray(0)
    private var currentPacket = 0
    private var durationUs = C.TIME_UNSET
    private var nextChunkTimeUs = C.TIME_UNSET

    private var pending = ByteArray(0)
    private var pendingSize = 0
    private val scratch = ByteArray(4)

    override fun sniff(input: ExtractorInput): Boolean {
        val header = ByteArray(16)
        if (!input.peekFully(header, 0, header.size, true)) return false
        input.resetPeekPosition()
        return header.contentEquals(ASF_HEADER_GUID)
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
        if (packetPositions.isEmpty()) return
        currentPacket = packetIndexForPosition(position)
        pendingSize = 0
        nextChunkTimeUs = C.TIME_UNSET
    }

    override fun release() = Unit

    override fun read(
        input: ExtractorInput,
        seekPosition: PositionHolder,
    ): Int =
        when (state) {
            STATE_READ_HEADER -> {
                readHeader(input)
                buildPacketIndex(input)
                state = STATE_READ_DATA
                currentPacket = 0
                seekPosition.position = dataStart
                Extractor.RESULT_SEEK
            }

            STATE_READ_DATA -> {
                readPackets(input)
            }

            else -> {
                Extractor.RESULT_END_OF_INPUT
            }
        }

    private fun readHeader(input: ExtractorInput) {
        val header = ByteArray(HEADER_PREFIX_SIZE)
        input.readFully(header, 0, header.size)
        if (!header.copyOfRange(0, 16).contentEquals(ASF_HEADER_GUID)) {
            throw ParserException.createForMalformedContainer("Invalid ASF header", null)
        }
        val headerSize = ExtractorIo.u64le(header, 16)
        val objectCount = ExtractorIo.u32le(header, 24).toInt()
        if (headerSize < HEADER_PREFIX_SIZE || objectCount <= 0 || objectCount > MAX_HEADER_OBJECTS) {
            throw ParserException.createForMalformedContainer("Invalid ASF header object count", null)
        }
        val headerEnd = headerSize.coerceAtMost(input.length.takeIf { it > 0 } ?: Long.MAX_VALUE)

        var filePropertiesSeen = false
        for (i in 0 until objectCount) {
            if (input.position + OBJECT_HEADER_SIZE > headerEnd) break
            val objectHeader = ByteArray(OBJECT_HEADER_SIZE)
            input.readFully(objectHeader, 0, objectHeader.size)
            val objectStart = input.position - OBJECT_HEADER_SIZE
            val objectSize = ExtractorIo.u64le(objectHeader, 16)
            if (objectSize < OBJECT_HEADER_SIZE) {
                throw ParserException.createForMalformedContainer("Invalid ASF object size", null)
            }
            val objectEnd = objectStart + objectSize
            when {
                guidEquals(objectHeader, ASF_FILE_PROPERTIES_GUID) -> {
                    val data = readObjectData(input, objectSize, MAX_FILE_PROPERTIES_SIZE)
                    parseFileProperties(data)
                    filePropertiesSeen = true
                }

                guidEquals(objectHeader, ASF_STREAM_PROPERTIES_GUID) -> {
                    val data = readObjectData(input, objectSize, MAX_STREAM_PROPERTIES_SIZE)
                    parseStreamProperties(data)
                }

                else -> {
                    if (objectEnd > input.position) {
                        skipForward(input, objectEnd.coerceAtMost(headerEnd) - input.position)
                    }
                }
            }
            if (input.position < objectEnd && objectEnd <= headerEnd) {
                skipForward(input, objectEnd - input.position)
            }
        }

        if (input.position < headerEnd) skipForward(input, headerEnd - input.position)
        val dataHeader = ByteArray(OBJECT_HEADER_SIZE)
        input.readFully(dataHeader, 0, dataHeader.size)
        if (!guidEquals(dataHeader, ASF_DATA_GUID)) {
            throw ParserException.createForMalformedContainer("ASF data object not found", null)
        }
        val dataObjectStart = input.position - OBJECT_HEADER_SIZE
        val dataObjectSize = ExtractorIo.u64le(dataHeader, 16)
        if (dataObjectSize < OBJECT_HEADER_SIZE + DATA_OBJECT_PREFIX_SIZE) {
            throw ParserException.createForMalformedContainer("Empty ASF data object", null)
        }
        dataStart = dataObjectStart + OBJECT_HEADER_SIZE + DATA_OBJECT_PREFIX_SIZE
        dataEnd =
            (dataObjectStart + dataObjectSize).coerceAtMost(
                input.length.takeIf { it > 0 } ?: Long.MAX_VALUE,
            )
        if (audioStreamNumber < 0) {
            throw ParserException.createForUnsupportedContainerFeature(
                when (unsupportedAudioCodecTag) {
                    WMA_LOSSLESS_FORMAT_TAG -> "WMA Lossless is not supported"
                    WMA_VOICE_FORMAT_TAG -> "WMA Voice is not supported"
                    else -> "No supported ASF audio stream"
                },
            )
        }
        if (codecName.isEmpty() || blockAlign <= 0 || sampleRate <= 0 || channelCount <= 0) {
            throw ParserException.createForUnsupportedContainerFeature("No supported ASF audio stream")
        }
        if (minPacketSize <= 0 || maxPacketSize <= 0) {
            throw ParserException.createForMalformedContainer("ASF packet size is missing", null)
        }
        if (dataStart >= dataEnd) {
            throw ParserException.createForMalformedContainer("Empty ASF data object", null)
        }
        if (input.position < dataStart) {
            skipForward(input, dataStart - input.position)
        }

        frameDurationUs = frameSamples * 1_000_000L / sampleRate
        val declaredDurationUs =
            if (filePropertiesSeen && playDurationNs > 0) {
                (playDurationNs / 10L - prerollMs * 1_000L).coerceAtLeast(0)
            } else {
                C.TIME_UNSET
            }
        durationUs = declaredDurationUs
    }

    private fun parseFileProperties(data: ByteArray) {
        if (data.size < FILE_PROPERTIES_SIZE) return
        playDurationNs = ExtractorIo.u64le(data, 40)
        prerollMs = ExtractorIo.u64le(data, 56)
        minPacketSize = ExtractorIo.u32le(data, 68).toInt()
        maxPacketSize = ExtractorIo.u32le(data, 72).toInt()
        if (maxPacketSize <= 0) maxPacketSize = minPacketSize
        if (minPacketSize <= 0) minPacketSize = maxPacketSize
        if (maxPacketSize < minPacketSize) maxPacketSize = minPacketSize
    }

    private fun parseStreamProperties(data: ByteArray) {
        if (data.size < STREAM_PROPERTIES_PREFIX_SIZE) return
        if (!guidEquals(data, ASF_AUDIO_STREAM_GUID)) return
        val typeSpecificLength = ExtractorIo.u32le(data, 40).toInt()
        val flags = ExtractorIo.u16le(data, 48)
        val streamNumber = flags and 0x7f
        if (streamNumber == 0 || streamNumber == audioStreamNumber) return
        val typeSpecificStart = STREAM_PROPERTIES_PREFIX_SIZE
        if (typeSpecificLength < 14 || typeSpecificStart + typeSpecificLength > data.size) return
        val waveFormatEx = data.copyOfRange(typeSpecificStart, typeSpecificStart + typeSpecificLength)
        val formatTag = waveFormatTag(waveFormatEx)
        if (formatTag == WMA_LOSSLESS_FORMAT_TAG || formatTag == WMA_VOICE_FORMAT_TAG) {
            unsupportedAudioCodecTag = formatTag
        }
        val parsed = parseWaveFormat(waveFormatEx) ?: return
        if (audioStreamNumber >= 0) return
        audioStreamNumber = streamNumber
        codecName = parsed.codecName
        blockAlign = parsed.blockAlign
        bitsPerCodedSample = parsed.bitsPerCodedSample
        channelCount = parsed.channels
        sampleRate = parsed.sampleRate
        averageBitrate = parsed.averageBitrate
        codecInitializationData = parsed.initializationData
        frameSamples = parsed.frameSamples
    }

    private fun waveFormatTag(data: ByteArray): Int {
        if (data.size < WAVEFORMATEX_SIZE) return -1
        val tag = ExtractorIo.u16le(data, 0)
        return if (tag == 0xFFFE && data.size >= WAVEFORMATEXTENSIBLE_SIZE) {
            ExtractorIo.u16le(data, WAVEFORMATEXTENSIBLE_SUBFORMAT_OFFSET)
        } else {
            tag
        }
    }

    private fun parseWaveFormat(data: ByteArray): WaveFormat? {
        if (data.size < WAVEFORMATEX_SIZE) return null
        var formatTag = ExtractorIo.u16le(data, 0)
        val channels = ExtractorIo.u16le(data, 2)
        val rate = ExtractorIo.u32le(data, 4).toInt()
        val averageBytesPerSecond = ExtractorIo.u32le(data, 8).toInt()
        val blockAlignValue = ExtractorIo.u16le(data, 12)
        val bits = ExtractorIo.u16le(data, 14)
        val cbSize = if (data.size >= 18) ExtractorIo.u16le(data, 16) else 0
        var extraStart = WAVEFORMATEX_SIZE
        if (formatTag == 0xFFFE && cbSize >= 22 && data.size >= WAVEFORMATEXTENSIBLE_SIZE) {
            formatTag = ExtractorIo.u16le(data, WAVEFORMATEXTENSIBLE_SUBFORMAT_OFFSET)
            extraStart = WAVEFORMATEXTENSIBLE_SIZE
        }
        val codec =
            when (formatTag) {
                0x0160 -> "wmav1"
                0x0161 -> "wmav2"
                0x0162 -> "wmapro"
                else -> return null
            }
        if (channels <= 0 || channels > MAX_CHANNELS || rate <= 0 || rate > MAX_SAMPLE_RATE) return null
        if (codec != "wmapro" && channels > 2) return null
        if (blockAlignValue <= 0 || blockAlignValue > MAX_BLOCK_ALIGN) return null
        val extraEnd = (extraStart + cbSize).coerceAtMost(data.size)
        val extra = if (extraEnd > extraStart) data.copyOfRange(extraStart, extraEnd) else ByteArray(0)
        val frameSamplesValue =
            if (codec == "wmapro") {
                if (extra.size < WMAPRO_HEADER_SIZE) return null
                val decodeFlags = ExtractorIo.u16le(extra, 14)
                1 shl frameLenBits(rate, version = 3, decodeFlags)
            } else {
                1 shl frameLenBits(rate, version = if (codec == "wmav1") 1 else 2, decodeFlags = 0)
            }
        val bitrate =
            if (averageBytesPerSecond > 0) {
                averageBytesPerSecond.toLong() * 8
            } else {
                blockAlignValue.toLong() * 8 * rate / frameSamplesValue
            }
        val codecBits = if (codec == "wmapro" && extra.size >= 2) ExtractorIo.u16le(extra, 0) else bits
        return WaveFormat(
            codecName = codec,
            channels = channels,
            sampleRate = rate,
            blockAlign = blockAlignValue,
            bitsPerCodedSample = codecBits,
            averageBitrate = bitrate.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            initializationData = data,
            frameSamples = frameSamplesValue,
        )
    }

    private fun frameLenBits(
        rate: Int,
        version: Int,
        decodeFlags: Int,
    ): Int {
        var bits =
            when {
                rate <= 16000 -> 9
                rate <= 22050 || (rate <= 32000 && version == 1) -> 10
                rate <= 48000 || version < 3 -> 11
                rate <= 96000 -> 12
                else -> 13
            }
        if (version == 3) {
            when (decodeFlags and 0x6) {
                0x2 -> bits++
                0x4 -> bits--
                0x6 -> bits -= 2
            }
        }
        return bits
    }

    private fun buildPacketIndex(input: ExtractorInput) {
        if (input.position < dataStart) skipForward(input, dataStart - input.position)
        val positions = LongList()
        val times = LongList()
        var position = dataStart
        var lastTime = 0L
        while (position + PACKET_HEADER_MIN_SIZE <= dataEnd && positions.size < MAX_INDEX_PACKETS) {
            if (input.position < position) skipForward(input, position - input.position)
            val packet = readPacketHeader(input) ?: break
            if (packet.length <= 0) break
            val timeUs = packet.timeUs.coerceAtLeast(lastTime)
            positions.add(position)
            times.add(timeUs)
            lastTime = timeUs
            val next = position + packet.length
            if (next <= position) break
            position = next
        }
        if (positions.size == 0) {
            throw ParserException.createForMalformedContainer("No ASF packets", null)
        }
        packetPositions = positions.toArray()
        packetTimesUs = times.toArray()
        if (durationUs == C.TIME_UNSET) {
            durationUs = (packetTimesUs.last() + frameDurationUs).coerceAtLeast(1)
        }
        val format =
            Format
                .Builder()
                .setContainerMimeType(ExtraMimeTypes.ASF)
                .setSampleMimeType(ExtraMimeTypes.WMA)
                .setCodecs(codecName)
                .setChannelCount(channelCount)
                .setSampleRate(sampleRate)
                .setAverageBitrate(averageBitrate)
                .setMaxInputSize(blockAlign)
                .setInitializationData(
                    listOf(codecInitializationData, wmaParameterBlock(blockAlign, bitsPerCodedSample)),
                ).build()
        extractorOutput.seekMap(AsfSeekMap(packetPositions, packetTimesUs, durationUs))
        trackOutput.format(format)
        trackOutput.durationUs(durationUs)
    }

    private fun readPackets(input: ExtractorInput): Int {
        if (currentPacket >= packetPositions.size) {
            state = STATE_END
            return Extractor.RESULT_END_OF_INPUT
        }
        val start = packetPositions[currentPacket]
        if (input.position < start) skipForward(input, start - input.position)
        val packet = readPacketHeader(input)
        if (packet == null) {
            currentPacket++
            return Extractor.RESULT_CONTINUE
        }
        val packetEnd = start + packet.length
        val payloadLimit = packetEnd - packet.padding
        val packetTimeUs = packet.timeUs
        if (nextChunkTimeUs == C.TIME_UNSET || packetTimeUs > nextChunkTimeUs) {
            nextChunkTimeUs = packetTimeUs
        }
        if (packet.hasPayloadInfo) {
            val packetLengthType = (packet.segmentType shr 6) and 0x03
            for (i in 0 until packet.payloadCount) {
                if (input.position >= payloadLimit) break
                val streamByte = readU8(input)
                val streamNumber = streamByte and 0x7f
                readPropertyValue(input, (packet.property shr 4) and 0x03)
                readPropertyValue(input, (packet.property shr 2) and 0x03)
                val replicatedSize = readPropertyValue(input, packet.property and 0x03)
                if (replicatedSize > 0) skipForward(input, replicatedSize.toLong())
                val payloadSize =
                    if (packetLengthType == 0) {
                        (payloadLimit - input.position).coerceAtLeast(0).toInt()
                    } else {
                        readPropertyValue(input, packetLengthType)
                    }
                if (payloadSize <= 0) continue
                if (streamNumber == audioStreamNumber) {
                    appendPayload(input, payloadSize.coerceAtMost((payloadLimit - input.position).toInt()))
                } else {
                    skipForward(input, payloadSize.toLong())
                }
            }
        } else {
            // Implicit payload length: the packet still starts with one payload header.
            if (input.position < payloadLimit) {
                val streamByte = readU8(input)
                val streamNumber = streamByte and 0x7f
                readPropertyValue(input, (packet.property shr 4) and 0x03)
                readPropertyValue(input, (packet.property shr 2) and 0x03)
                val replicatedSize = readPropertyValue(input, packet.property and 0x03)
                if (replicatedSize > 0) skipForward(input, replicatedSize.toLong())
                val payloadSize = (payloadLimit - input.position).coerceAtLeast(0).toInt()
                if (payloadSize > 0) {
                    if (streamNumber == audioStreamNumber) {
                        appendPayload(input, payloadSize)
                    } else {
                        skipForward(input, payloadSize.toLong())
                    }
                }
            }
        }
        if (input.position < packetEnd) skipForward(input, packetEnd - input.position)
        currentPacket++
        return Extractor.RESULT_CONTINUE
    }

    private fun appendPayload(
        input: ExtractorInput,
        size: Int,
    ) {
        if (size <= 0) return
        ensurePendingCapacity(pendingSize + size)
        input.readFully(pending, pendingSize, size)
        pendingSize += size
        while (pendingSize >= blockAlign) {
            val timeUs =
                if (nextChunkTimeUs == C.TIME_UNSET) 0L else nextChunkTimeUs
            trackOutput.sampleData(ParsableByteArray(pending, blockAlign), blockAlign)
            trackOutput.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, blockAlign, 0, null)
            nextChunkTimeUs = timeUs + frameDurationUs
            pendingSize -= blockAlign
            if (pendingSize > 0) System.arraycopy(pending, blockAlign, pending, 0, pendingSize)
        }
    }

    private fun ensurePendingCapacity(required: Int) {
        if (pending.size >= required) return
        var capacity = maxOf(pending.size * 2, blockAlign * 2)
        while (capacity < required) capacity *= 2
        pending = pending.copyOf(capacity)
    }

    private fun readPacketHeader(input: ExtractorInput): PacketHeader? {
        val start = input.position
        var first = readU8(input)
        var flags: Int
        if (first and 0x80 != 0) {
            if (first and 0x60 == 0) {
                readU8(input)
                readU8(input)
                val extra = (first and 0x0F) - 2
                if (extra > 0) skipForward(input, extra.toLong())
            }
            flags = readU8(input)
        } else {
            flags = first
        }
        val property = readU8(input)
        val length =
            readHeaderValue(input, (flags shr 5) and 0x03, maxPacketSize.toLong())
        readHeaderValue(input, (flags shr 1) and 0x03, 0)
        val padding = readHeaderValue(input, (flags shr 3) and 0x03, 0).toInt()
        val timeUs = readLe32(input).toLong() * 1000L
        readLe16(input)
        if (length <= 0) return null
        var payloadCount = 1
        var segmentType = 0
        var hasPayloadInfo = false
        if (flags and 0x01 != 0) {
            segmentType = readU8(input)
            payloadCount = segmentType and 0x3f
            hasPayloadInfo = true
            if (payloadCount == 0) return null
        }
        val headerSize = input.position - start
        if (headerSize > length || padding >= length) return null
        return PacketHeader(
            length = length,
            padding = padding,
            timeUs = timeUs,
            property = property,
            payloadCount = payloadCount,
            segmentType = segmentType,
            hasPayloadInfo = hasPayloadInfo,
        )
    }

    private fun readHeaderValue(
        input: ExtractorInput,
        type: Int,
        defaultValue: Long,
    ): Long =
        when (type) {
            0 -> defaultValue
            1 -> readU8(input).toLong()
            2 -> readLe16(input).toLong()
            else -> readLe32(input).toLong()
        }

    private fun readPropertyValue(
        input: ExtractorInput,
        type: Int,
    ): Int =
        when (type) {
            0 -> 0
            1 -> readU8(input)
            2 -> readLe16(input)
            else -> readLe32(input)
        }

    private fun readObjectData(
        input: ExtractorInput,
        objectSize: Long,
        maxSize: Int,
    ): ByteArray {
        val dataSize = (objectSize - OBJECT_HEADER_SIZE).coerceAtMost(maxSize.toLong()).toInt()
        val data = ByteArray(dataSize)
        input.readFully(data, 0, data.size)
        val objectEnd = input.position - data.size - OBJECT_HEADER_SIZE + objectSize
        if (input.position < objectEnd) skipForward(input, objectEnd - input.position)
        return data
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

    private fun packetIndexForPosition(position: Long): Int {
        var low = 0
        var high = packetPositions.size - 1
        var result = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (packetPositions[middle] <= position) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    private fun guidEquals(
        data: ByteArray,
        guid: ByteArray,
        offset: Int = 0,
    ): Boolean {
        if (offset + guid.size > data.size) return false
        for (i in guid.indices) {
            if (data[offset + i] != guid[i]) return false
        }
        return true
    }

    private fun readU8(input: ExtractorInput): Int {
        input.readFully(scratch, 0, 1)
        return scratch[0].toInt() and 0xFF
    }

    private fun readLe16(input: ExtractorInput): Int {
        input.readFully(scratch, 0, 2)
        return ExtractorIo.u16le(scratch, 0)
    }

    private fun readLe32(input: ExtractorInput): Int {
        input.readFully(scratch, 0, 4)
        return ExtractorIo.u32le(scratch, 0).toInt()
    }

    private fun wmaParameterBlock(
        blockAlign: Int,
        bits: Int,
    ): ByteArray =
        byteArrayOf(
            blockAlign.toByte(),
            (blockAlign ushr 8).toByte(),
            (blockAlign ushr 16).toByte(),
            (blockAlign ushr 24).toByte(),
            bits.toByte(),
            (bits ushr 8).toByte(),
            (bits ushr 16).toByte(),
            (bits ushr 24).toByte(),
        )

    private data class WaveFormat(
        val codecName: String,
        val channels: Int,
        val sampleRate: Int,
        val blockAlign: Int,
        val bitsPerCodedSample: Int,
        val averageBitrate: Int,
        val initializationData: ByteArray,
        val frameSamples: Int,
    )

    private data class PacketHeader(
        val length: Long,
        val padding: Int,
        val timeUs: Long,
        val property: Int,
        val payloadCount: Int,
        val segmentType: Int,
        val hasPayloadInfo: Boolean,
    )

    private class AsfSeekMap(
        private val positions: LongArray,
        private val timesUs: LongArray,
        private val durationUs: Long,
    ) : SeekMap {
        override fun isSeekable(): Boolean = true

        override fun getDurationUs(): Long = durationUs

        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            var low = 0
            var high = timesUs.size - 1
            var result = 0
            while (low <= high) {
                val middle = (low + high) ushr 1
                if (timesUs[middle] <= timeUs) {
                    result = middle
                    low = middle + 1
                } else {
                    high = middle - 1
                }
            }
            return SeekMap.SeekPoints(SeekPoint(timesUs[result], positions[result]))
        }
    }

    private class LongList {
        private var values = LongArray(64)
        var size = 0
            private set

        fun add(value: Long) {
            if (size == values.size) values = values.copyOf(values.size * 2)
            values[size++] = value
        }

        fun toArray(): LongArray = values.copyOf(size)
    }

    private companion object {
        const val STATE_READ_HEADER = 0
        const val STATE_READ_DATA = 1
        const val STATE_END = 2

        val ASF_HEADER_GUID = guid(0x30, 0x26, 0xB2, 0x75, 0x8E, 0x66, 0xCF, 0x11, 0xA6, 0xD9, 0x00, 0xAA, 0x00, 0x62, 0xCE, 0x6C)
        val ASF_DATA_GUID = guid(0x36, 0x26, 0xB2, 0x75, 0x8E, 0x66, 0xCF, 0x11, 0xA6, 0xD9, 0x00, 0xAA, 0x00, 0x62, 0xCE, 0x6C)
        val ASF_FILE_PROPERTIES_GUID = guid(0xA1, 0xDC, 0xAB, 0x8C, 0x47, 0xA9, 0xCF, 0x11, 0x8E, 0xE4, 0x00, 0xC0, 0x0C, 0x20, 0x53, 0x65)
        val ASF_STREAM_PROPERTIES_GUID = guid(0x91, 0x07, 0xDC, 0xB7, 0xB7, 0xA9, 0xCF, 0x11, 0x8E, 0xE6, 0x00, 0xC0, 0x0C, 0x20, 0x53, 0x65)
        val ASF_AUDIO_STREAM_GUID = guid(0x40, 0x9E, 0x69, 0xF8, 0x4D, 0x5B, 0xCF, 0x11, 0xA8, 0xFD, 0x00, 0x80, 0x5F, 0x5C, 0x44, 0x2B)

        fun guid(vararg bytes: Int): ByteArray = ByteArray(bytes.size) { bytes[it].toByte() }

        const val HEADER_PREFIX_SIZE = 30
        const val OBJECT_HEADER_SIZE = 24
        const val DATA_OBJECT_PREFIX_SIZE = 26
        const val FILE_PROPERTIES_SIZE = 80
        const val STREAM_PROPERTIES_PREFIX_SIZE = 54
        const val WAVEFORMATEX_SIZE = 18
        const val WAVEFORMATEXTENSIBLE_SIZE = 40
        const val WAVEFORMATEXTENSIBLE_SUBFORMAT_OFFSET = 24
        const val WMAPRO_HEADER_SIZE = 18
        const val WMA_LOSSLESS_FORMAT_TAG = 0x0163
        const val WMA_VOICE_FORMAT_TAG = 0x000A
        const val PACKET_HEADER_MIN_SIZE = 12
        const val MAX_HEADER_OBJECTS = 1024
        const val MAX_FILE_PROPERTIES_SIZE = 1024
        const val MAX_STREAM_PROPERTIES_SIZE = 1 shl 20
        const val MAX_CHANNELS = 8
        const val MAX_SAMPLE_RATE = 192_000
        const val MAX_BLOCK_ALIGN = 1 shl 20
        const val MAX_INDEX_PACKETS = 1_000_000
    }
}
