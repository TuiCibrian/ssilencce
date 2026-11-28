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

package com.ssilencce.data.local.extra

import com.ssilencce.playback.extractor.ExtraFormatKind
import com.ssilencce.playback.extractor.ExtractorIo
import java.io.File
import java.io.RandomAccessFile

/**
 * Minimal header reader used only when TagLib cannot report a duration for an extra-format file.
 * It reads a few dozen bytes per file, so a scan never opens the audio data itself.
 */
internal object ExtraFormatFileProbe {
    fun durationMs(
        file: File,
        kind: ExtraFormatKind,
    ): Long? =
        runCatching {
            RandomAccessFile(file, "r").use { input ->
                when (kind) {
                    ExtraFormatKind.AIFF -> aiffDurationMs(input)
                    ExtraFormatKind.DSF -> dsfDurationMs(input)
                    ExtraFormatKind.DFF -> dffDurationMs(input)
                    ExtraFormatKind.APE -> apeDurationMs(input)
                    ExtraFormatKind.WMA -> asfDurationMs(input)
                }
            }
        }.getOrNull()

    private fun aiffDurationMs(input: RandomAccessFile): Long? {
        val header = ByteArray(12)
        input.readFully(header)
        if (!ExtractorIo.isAscii(header, 0, "FORM")) return null
        val chunkHeader = ByteArray(8)
        while (true) {
            if (input.read(chunkHeader) != chunkHeader.size) return null
            val id = ExtractorIo.readAscii(chunkHeader, 0, 4)
            val size = ExtractorIo.u32be(chunkHeader, 4)
            if (id == "COMM") {
                val comm = ByteArray(minOf(size, 64).toInt())
                input.readFully(comm)
                if (comm.size < 18) return null
                val frames = ExtractorIo.u32be(comm, 2)
                val rate = ExtractorIo.extendedFloat80(comm, 8)
                if (rate <= 0.0) return null
                return (frames * 1000.0 / rate).toLong()
            }
            input.seek(input.filePointer + size + (size and 1L))
        }
    }

    private fun apeDurationMs(input: RandomAccessFile): Long? {
        val leading = ByteArray(10)
        input.readFully(leading)
        var junk = 0L
        if (ExtractorIo.isAscii(leading, 0, "ID3")) {
            val size =
                ((leading[6].toInt() and 0x7F) shl 21) or
                    ((leading[7].toInt() and 0x7F) shl 14) or
                    ((leading[8].toInt() and 0x7F) shl 7) or
                    (leading[9].toInt() and 0x7F)
            val footer = if (leading[5].toInt() and 0x10 != 0) 10 else 0
            junk = (10 + size + footer).toLong()
            input.seek(junk)
        } else {
            input.seek(0)
        }
        val descriptor = ByteArray(52)
        input.readFully(descriptor)
        if (!ExtractorIo.isAscii(descriptor, 0, "MAC ")) return null
        val descriptorLength = ExtractorIo.u32le(descriptor, 8)
        input.seek(junk + descriptorLength)
        val header = ByteArray(24)
        input.readFully(header)
        val blocksPerFrame = ExtractorIo.u32le(header, 4)
        val finalFrameBlocks = ExtractorIo.u32le(header, 8)
        val totalFrames = ExtractorIo.u32le(header, 12)
        val sampleRate = ExtractorIo.u32le(header, 20)
        if (blocksPerFrame <= 0 || finalFrameBlocks <= 0 || totalFrames <= 0 || sampleRate <= 0) return null
        val samples = blocksPerFrame * (totalFrames - 1) + finalFrameBlocks
        return samples * 1000 / sampleRate
    }

    private fun asfDurationMs(input: RandomAccessFile): Long? {
        val header = ByteArray(30)
        input.readFully(header)
        if (!ExtractorIo.isAscii(header, 0, "0&")) return null
        val objectCount = ExtractorIo.u32le(header, 24).toInt()
        if (objectCount <= 0 || objectCount > 1024) return null
        val objectHeader = ByteArray(24)
        repeat(objectCount) {
            input.readFully(objectHeader)
            val size = ExtractorIo.u64le(objectHeader, 16)
            if (size < 24) return null
            if (ExtractorIo.u32le(objectHeader, 0).toInt() == 0x8CABDCA1.toInt() &&
                ExtractorIo.u32le(objectHeader, 4).toInt() == 0x11CFA947.toInt()
            ) {
                val data = ByteArray(minOf(size - 24, 80).toInt())
                input.readFully(data)
                if (data.size < 64) return null
                val playDurationNs = ExtractorIo.u64le(data, 40)
                val prerollMs = ExtractorIo.u64le(data, 56)
                if (playDurationNs <= 0) return null
                return (playDurationNs / 10_000L - prerollMs).coerceAtLeast(0)
            }
            input.seek(input.filePointer + size - 24)
        }
        return null
    }

    private fun dsfDurationMs(input: RandomAccessFile): Long? {
        val header = ByteArray(28)
        input.readFully(header)
        if (!ExtractorIo.isAscii(header, 0, "DSD ")) return null
        input.seek(28)
        val fmtHeader = ByteArray(12)
        input.readFully(fmtHeader)
        if (!ExtractorIo.isAscii(fmtHeader, 0, "fmt ")) return null
        val fmt = ByteArray(40)
        input.readFully(fmt)
        val rate = ExtractorIo.u32le(fmt, 16)
        val sampleCount = ExtractorIo.u64le(fmt, 24)
        if (rate <= 0 || sampleCount <= 0) return null
        return sampleCount * 1000 / rate
    }

    private fun dffDurationMs(input: RandomAccessFile): Long? {
        val header = ByteArray(16)
        input.readFully(header)
        if (!ExtractorIo.isAscii(header, 0, "FRM8") || !ExtractorIo.isAscii(header, 12, "DSD ")) return null
        var sampleRate = 0L
        var channels = 0
        var dataSize = -1L
        val chunkHeader = ByteArray(12)
        while (input.read(chunkHeader) == chunkHeader.size) {
            val id = ExtractorIo.readAscii(chunkHeader, 0, 4)
            val size = ExtractorIo.u64be(chunkHeader, 4)
            val chunkStart = input.filePointer
            when (id) {
                "PROP" -> {
                    val form = ByteArray(4)
                    input.readFully(form)
                    val propEnd = minOf(chunkStart + size, input.length())
                    while (input.filePointer + 12 <= propEnd) {
                        val subHeader = ByteArray(12)
                        input.readFully(subHeader)
                        val subId = ExtractorIo.readAscii(subHeader, 0, 4)
                        val subSize = ExtractorIo.u64be(subHeader, 4)
                        val subStart = input.filePointer
                        when (subId) {
                            "FS  " -> {
                                val value = ByteArray(4)
                                input.readFully(value)
                                sampleRate = ExtractorIo.u32be(value, 0)
                            }

                            "CHNL" -> {
                                val value = ByteArray(2)
                                input.readFully(value)
                                channels = ExtractorIo.u16be(value, 0)
                            }
                        }
                        input.seek(subStart + subSize + (subSize and 1L))
                    }
                    input.seek(propEnd)
                }

                "DSD " -> {
                    dataSize = size
                    break
                }

                else -> {
                    input.seek(chunkStart + size + (size and 1L))
                }
            }
        }
        if (sampleRate <= 0 || channels <= 0 || dataSize <= 0) return null
        val bits = dataSize / channels * 8
        return bits * 1000 / sampleRate
    }
}
