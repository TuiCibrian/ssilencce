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

package com.ssilencce.data.download

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

/**
 * Minimal hand-written ID3v2.3 codec for the run-12 download pipeline.
 *
 * The kyant TagLib wrapper exposes only a property map and pictures (no raw
 * `USLT`/`SYLT` frames) and Jaudiotagger's `FrameBodySYLT` takes an opaque
 * payload instead of structured line entries, so the v2.3 header is written
 * here directly: text frames as UTF-16 (encoding 1, the v2.3-legal form the
 * guide allows), `USLT`/`SYLT` as UTF-8 with language `XXX`. Existing tags
 * of any ID3v2 version (and a trailing ID3v1 block) are stripped while the
 * audio bytes are preserved untouched; [replaceTag] swaps the tag through a
 * temporary sibling file so a failure cannot truncate the MP3.
 */
internal object Id3v23TagCodec {
    data class Frame(
        val id: String,
        val body: ByteArray,
    )

    data class ParsedTag(
        val majorVersion: Int,
        val frames: List<Frame>,
    )

    data class UsltFrame(
        val encoding: Int,
        val language: String,
        val description: String,
        val text: String,
    )

    data class TxxxFrame(
        val description: String,
        val value: String,
    )

    data class SyltEntry(
        val text: String,
        val timestampMs: Long,
    )

    data class SyltFrame(
        val encoding: Int,
        val language: String,
        val timestampFormat: Int,
        val contentType: Int,
        val description: String,
        val entries: List<SyltEntry>,
    )

    private const val HEADER_SIZE = 10
    private const val FRAME_HEADER_SIZE = 10
    private const val ID3V1_SIZE = 128
    private const val SYNCED_LYRICS_LANGUAGE = "XXX"

    private val TIMESTAMP_REGEX = Regex("""\[(\d+):(\d{1,2})(?:\.(\d+))?]""")

    /** Parses an ID3v2.3/v2.4 tag; null when the bytes carry no usable v2.3+ tag. */
    fun readTag(bytes: ByteArray): ParsedTag? {
        val headerSize = tagTotalSize(bytes) ?: return null
        val major = bytes[3].toInt() and 0xFF
        if (major < 3) {
            return null
        }
        val tagEnd = minOf(bytes.size, HEADER_SIZE + synchsafeSize(bytes, 6))
        val frames = mutableListOf<Frame>()
        var offset = HEADER_SIZE
        while (offset + FRAME_HEADER_SIZE <= tagEnd) {
            val idBytes = bytes.copyOfRange(offset, offset + 4)
            if (idBytes[0].toInt() == 0) {
                break
            }
            val id = String(idBytes, StandardCharsets.US_ASCII)
            if (!id.all { it in 'A'..'Z' || it in '0'..'9' }) {
                break
            }
            val frameSize =
                if (major >= 4) {
                    synchsafeSize(bytes, offset + 4)
                } else {
                    uint32Size(bytes, offset + 4)
                }
            val bodyStart = offset + FRAME_HEADER_SIZE
            val bodyEnd = bodyStart + frameSize
            if (frameSize < 0 || bodyEnd > tagEnd) {
                break
            }
            frames += Frame(id, bytes.copyOfRange(bodyStart, bodyEnd))
            offset = bodyEnd
        }
        return ParsedTag(major, frames)
    }

    fun readTag(file: File): ParsedTag? = readTag(file.readBytes())

    /** Returns [bytes] without its ID3v2 header/footer and ID3v1 block, if any. */
    fun stripTag(bytes: ByteArray): ByteArray {
        var audio = bytes
        tagTotalSize(audio)?.let { total ->
            val footerExtra = if (audio.size >= HEADER_SIZE && audio[5].toInt() and 0x10 != 0) HEADER_SIZE else 0
            audio = audio.copyOfRange(minOf(total + footerExtra, audio.size), audio.size)
        }
        if (audio.size >= ID3V1_SIZE) {
            val v1Start = audio.size - ID3V1_SIZE
            if (String(audio, v1Start, 3, StandardCharsets.US_ASCII) == "TAG") {
                audio = audio.copyOfRange(0, v1Start)
            }
        }
        return audio
    }

    /** Encodes [frames] as an ID3v2.3 tag (plain frame sizes, synchsafe header size). */
    fun encodeTag(frames: List<Frame>): ByteArray {
        val body = mutableListOf<Byte>()
        frames.forEach { frame ->
            require(frame.id.length == 4) { "Invalid ID3v2.3 frame id: ${frame.id}" }
            body.addAll(frame.id.toByteArray(StandardCharsets.US_ASCII).asIterable())
            body.addAll(uint32Bytes(frame.body.size))
            body.add(0)
            body.add(0)
            body.addAll(frame.body.asIterable())
        }
        val out = mutableListOf<Byte>()
        out.addAll("ID3".toByteArray(StandardCharsets.US_ASCII).asIterable())
        out.add(3)
        out.add(0)
        out.add(0)
        out.addAll(synchsafeBytes(body.size))
        out.addAll(body)
        return out.toByteArray()
    }

    /** Replaces the tag of [file] with [frames], keeping the audio bytes as-is. */
    fun replaceTag(
        file: File,
        frames: List<Frame>,
    ) {
        val audio = stripTag(file.readBytes())
        val tagged = encodeTag(frames) + audio
        val parent = file.parentFile ?: File(".")
        val temp = File.createTempFile(file.name, ".tmp", parent)
        try {
            FileOutputStream(temp).use { it.write(tagged) }
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
            }
        } finally {
            if (temp.exists()) {
                temp.delete()
            }
        }
    }

    // -- Frame body builders -------------------------------------------------

    /** Text frame body: UTF-16 with BOM (encoding 1, legal in v2.3). */
    fun textBody(text: String): ByteArray = byteArrayOf(1, 0xFF.toByte(), 0xFE.toByte()) + text.toByteArray(StandardCharsets.UTF_16LE)

    /** `COMM` body: UTF-8, language `eng`, empty description. */
    fun commBody(text: String): ByteArray = byteArrayOf(3) + "eng".toByteArray(StandardCharsets.US_ASCII) + byteArrayOf(0) + text.toByteArray(StandardCharsets.UTF_8)

    /**
     * `TXXX` body: UTF-16 with BOM (encoding 1, the v2.3-legal text form used
     * by [textBody]), the description NUL-terminated (double NUL for UTF-16),
     * then the value in the same encoding.
     */
    fun txxxBody(
        description: String,
        value: String,
    ): ByteArray {
        val out = mutableListOf<Byte>()
        out.add(1)
        out.add(0xFF.toByte())
        out.add(0xFE.toByte())
        out.addAll(description.toByteArray(StandardCharsets.UTF_16LE).asIterable())
        out.add(0)
        out.add(0)
        out.addAll(value.toByteArray(StandardCharsets.UTF_16LE).asIterable())
        return out.toByteArray()
    }

    /** `APIC` body: ISO-8859-1, `image/jpeg`, picture type 3 (front cover), empty description. */
    fun apicBody(jpeg: ByteArray): ByteArray = byteArrayOf(0) + "image/jpeg".toByteArray(StandardCharsets.US_ASCII) + byteArrayOf(0, 3, 0) + jpeg

    /** `USLT` body: UTF-8, language `XXX`, empty description, whole `.lrc` text. */
    fun usltBody(text: String): ByteArray = byteArrayOf(3) + SYNCED_LYRICS_LANGUAGE.toByteArray(StandardCharsets.US_ASCII) + byteArrayOf(0) + text.toByteArray(StandardCharsets.UTF_8)

    /**
     * `SYLT` body: UTF-8, language `XXX`, timestamp format 2 (milliseconds),
     * content type 1 (lyrics), empty description, then one entry per `.lrc`
     * line: the full line (timestamp tag included) NUL-terminated, followed
     * by its 4-byte big-endian millisecond timestamp (0 without a tag).
     */
    fun syltBody(lrcText: String): ByteArray {
        val out = mutableListOf<Byte>()
        out.add(3)
        out.addAll(SYNCED_LYRICS_LANGUAGE.toByteArray(StandardCharsets.US_ASCII).asIterable())
        out.add(2)
        out.add(1)
        out.add(0)
        syltEntriesFor(lrcText).forEach { entry ->
            out.addAll(entry.text.toByteArray(StandardCharsets.UTF_8).asIterable())
            out.add(0)
            out.addAll(uint32Bytes(entry.timestampMs.coerceIn(0L, 0xFFFF_FFFFL).toInt()))
        }
        return out.toByteArray()
    }

    /** The SYLT entries for [lrcText]: one per line, timestamp-tag time or 0. */
    fun syltEntriesFor(lrcText: String): List<SyltEntry> = lrcText.lines().map { line -> SyltEntry(line, timestampMsOf(line)) }

    /** Milliseconds of the first `[mm:ss.xx]` tag in [line], or 0 when there is none. */
    fun timestampMsOf(line: String): Long {
        val match = TIMESTAMP_REGEX.find(line) ?: return 0L
        val minutes = match.groupValues[1].toLongOrNull() ?: return 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: return 0L
        val fraction =
            match.groupValues
                .getOrNull(3)
                .orEmpty()
                .padEnd(3, '0')
                .take(3)
        val millis = fraction.toLongOrNull() ?: 0L
        return minutes * 60_000L + seconds * 1_000L + millis
    }

    // -- Frame body parsers --------------------------------------------------

    /** Decodes a text frame body (any v2 encoding byte) without trailing NULs. */
    fun decodeTextBody(body: ByteArray): String {
        if (body.isEmpty()) {
            return ""
        }
        val encoding = body[0].toInt() and 0xFF
        return decodeBytes(body.copyOfRange(1, body.size), encoding).trimEnd('\u0000')
    }

    /** Parses a `TXXX` body (any v2 encoding byte) into description and value. */
    fun parseTxxx(body: ByteArray): TxxxFrame? {
        if (body.isEmpty()) return null
        val encoding = body[0].toInt() and 0xFF
        val terminator = indexOfTerminator(body, 1, encoding)
        if (terminator < 0) return null
        val description = decodeBytes(body.copyOfRange(1, terminator), encoding)
        val valueStart = terminator + terminatorSize(encoding)
        if (valueStart > body.size) return null
        val value = decodeBytes(body.copyOfRange(valueStart, body.size), encoding).trimEnd('\u0000')
        return TxxxFrame(description, value)
    }

    fun parseUslt(body: ByteArray): UsltFrame? {
        val (encoding, language, description, textStart) = parseLanguageDescription(body) ?: return null
        val text = decodeBytes(body.copyOfRange(textStart, body.size), encoding).trimEnd('\u0000')
        return UsltFrame(encoding, language, description, text)
    }

    fun parseSylt(body: ByteArray): SyltFrame? {
        // SYLT layout: encoding, language, timestamp format, content type,
        // description, then the synchronised entries.
        if (body.size < 7) {
            return null
        }
        val encoding = body[0].toInt() and 0xFF
        val language = String(body, 1, 3, StandardCharsets.US_ASCII)
        val timestampFormat = body[4].toInt() and 0xFF
        val contentType = body[5].toInt() and 0xFF
        val terminator = indexOfTerminator(body, 6, encoding)
        if (terminator < 0) {
            return null
        }
        val description = decodeBytes(body.copyOfRange(6, terminator), encoding)
        var offset = terminator + terminatorSize(encoding)
        val entries = mutableListOf<SyltEntry>()
        while (offset < body.size) {
            val terminator = indexOfTerminator(body, offset, encoding)
            if (terminator < 0 || terminator + terminatorSize(encoding) + 4 > body.size) {
                break
            }
            val text = decodeBytes(body.copyOfRange(offset, terminator), encoding)
            val timestampOffset = terminator + terminatorSize(encoding)
            val timestamp = uint32Size(body, timestampOffset).toLong() and 0xFFFF_FFFFL
            entries += SyltEntry(text, timestamp)
            offset = timestampOffset + 4
        }
        return SyltFrame(encoding, language, timestampFormat, contentType, description, entries)
    }

    // -- Internals ------------------------------------------------------------

    private data class LanguageDescription(
        val encoding: Int,
        val language: String,
        val description: String,
        val textStart: Int,
    )

    private fun parseLanguageDescription(body: ByteArray): LanguageDescription? {
        if (body.size < 4) {
            return null
        }
        val encoding = body[0].toInt() and 0xFF
        val language = String(body, 1, 3, StandardCharsets.US_ASCII)
        val terminator = indexOfTerminator(body, 4, encoding)
        if (terminator < 0) {
            return null
        }
        val description = decodeBytes(body.copyOfRange(4, terminator), encoding)
        return LanguageDescription(encoding, language, description, terminator + terminatorSize(encoding))
    }

    private fun decodeBytes(
        bytes: ByteArray,
        encoding: Int,
    ): String =
        when (encoding) {
            1 -> String(bytes, StandardCharsets.UTF_16)
            2 -> String(bytes, StandardCharsets.UTF_16BE)
            3 -> String(bytes, StandardCharsets.UTF_8)
            else -> String(bytes, StandardCharsets.ISO_8859_1)
        }

    private fun terminatorSize(encoding: Int): Int = if (encoding == 1 || encoding == 2) 2 else 1

    private fun indexOfTerminator(
        bytes: ByteArray,
        start: Int,
        encoding: Int,
    ): Int {
        if (encoding == 1 || encoding == 2) {
            var i = start
            while (i + 1 < bytes.size) {
                if (bytes[i].toInt() == 0 && bytes[i + 1].toInt() == 0) {
                    return i
                }
                i += 2
            }
            return -1
        }
        for (i in start until bytes.size) {
            if (bytes[i].toInt() == 0) {
                return i
            }
        }
        return -1
    }

    /** Total header size (10 + synchsafe tag size) or null when no ID3 header is present. */
    private fun tagTotalSize(bytes: ByteArray): Int? {
        if (bytes.size < HEADER_SIZE) {
            return null
        }
        if (String(bytes, 0, 3, StandardCharsets.US_ASCII) != "ID3") {
            return null
        }
        return HEADER_SIZE + synchsafeSize(bytes, 6)
    }

    private fun synchsafeSize(
        bytes: ByteArray,
        offset: Int,
    ): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun uint32Size(
        bytes: ByteArray,
        offset: Int,
    ): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun synchsafeBytes(value: Int): List<Byte> =
        listOf(
            ((value shr 21) and 0x7F).toByte(),
            ((value shr 14) and 0x7F).toByte(),
            ((value shr 7) and 0x7F).toByte(),
            (value and 0x7F).toByte(),
        )

    private fun uint32Bytes(value: Int): List<Byte> =
        listOf(
            ((value ushr 24) and 0xFF).toByte(),
            ((value ushr 16) and 0xFF).toByte(),
            ((value ushr 8) and 0xFF).toByte(),
            (value and 0xFF).toByte(),
        )
}
