/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.lyrics.ai

import com.ssilencce.data.remote.ai.TranscriptionResult
import com.ssilencce.data.remote.ai.TranscriptionSegment
import com.ssilencce.data.remote.ai.TranscriptionWord
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/** One formatted lyric line. [startMs] is only meaningful for synchronized lyrics. */
data class AiLyricsLine(
    val text: String,
    val startMs: Long,
)

/** Lyrics ready for review: either LRC-timed lines or plain text lines. */
data class AiFormattedLyrics(
    val lines: List<AiLyricsLine>,
    val synchronized: Boolean,
) {
    fun render(): String =
        if (synchronized) {
            lines.joinToString("\n") { line ->
                "[${formatTimestamp(line.startMs)}] ${line.text}"
            }
        } else {
            lines.joinToString("\n") { it.text }
        }

    private fun formatTimestamp(ms: Long): String {
        val totalCentis = (ms.coerceAtLeast(0L) / 10L)
        val minutes = totalCentis / 6000L
        val seconds = (totalCentis % 6000L) / 100L
        val centis = totalCentis % 100L
        return String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centis)
    }
}

sealed interface AiLyricsFormatResult {
    data class Formatted(
        val lyrics: AiFormattedLyrics,
    ) : AiLyricsFormatResult

    data object NoSpeech : AiLyricsFormatResult
}

/**
 * Converts a provider transcription into reviewable lyrics.
 *
 * Timed responses become standard `[mm:ss.xx]` LRC lines: long segments are split into singable
 * lines using word timestamps when they match the segment text (otherwise proportionally across
 * the segment), times are monotonic and clamped to the song duration, and empty, non-speech or
 * consecutive duplicate lines are dropped. Responses without timestamps become plain lyrics.
 */
object AiLyricsFormatter {
    private const val MAX_LINE_CHARS = 42
    private const val MAX_LINE_DURATION_MS = 7_000L
    private const val MIN_COMMA_SPLIT_CHARS = 18

    private val WHITESPACE = Regex("\\s+")
    private val WORD_WITH_TRAILING_SPACE = Regex("\\S+\\s*")
    private val NON_SPEECH_ANNOTATIONS =
        setOf(
            "blank audio",
            "music",
            "no speech",
            "silence",
            "applause",
            "laughter",
            "instrumental",
            "sound effect",
            "sound effects",
            "clean",
            "subtitle",
            "subtitles",
        )

    fun format(
        result: TranscriptionResult,
        songDurationMs: Long,
    ): AiLyricsFormatResult {
        val limitMs = songDurationMs.takeIf { it > 0L }
        if (result.segments.isNotEmpty()) {
            val rawLines =
                result.segments.flatMap { segment ->
                    linesForSegment(segment, result.words.orEmpty(), limitMs)
                }
            return formatTimed(rawLines, limitMs)
        }
        if (!result.words.isNullOrEmpty()) {
            val tokens =
                result.words
                    .mapNotNull { word -> word.tokenOrNull() }
            val rawLines = groupTokens(tokens)
            return formatTimed(rawLines, limitMs)
        }
        return formatPlain(result.text)
    }

    private fun linesForSegment(
        segment: TranscriptionSegment,
        allWords: List<TranscriptionWord>,
        limitMs: Long?,
    ): List<RawLine> {
        val text = segment.text.replace(WHITESPACE, " ").trim()
        if (text.isEmpty()) return emptyList()
        val startMs = segment.startSeconds.toMillis()
        if (limitMs != null && startMs >= limitMs) return emptyList()
        val rawEnd = segment.endSeconds.toMillis()
        val endMs =
            max(startMs, rawEnd).let { end ->
                if (limitMs != null) end.coerceAtMost(limitMs) else end
            }
        val segmentWords =
            allWords.filter { word ->
                val wordRank = word.word.trim()
                if (wordRank.isEmpty()) return@filter false
                val wordStart = word.startSeconds.toMillis()
                val wordEnd = max(wordStart, word.endSeconds.toMillis())
                if (endMs == startMs) {
                    wordStart in startMs..endMs
                } else {
                    wordStart < endMs && wordEnd > startMs
                }
            }
        if (segmentWords.isNotEmpty()) {
            val wordTokens =
                segmentWords.sortedBy { it.startSeconds }.map { word ->
                    val wordStart = word.startSeconds.toMillis()
                    TimedToken(
                        raw = word.word,
                        startMs = wordStart,
                        endMs = max(wordStart, word.endSeconds.toMillis()),
                    )
                }
            val wordsText = wordTokens.joinToString("") { it.raw }.replace(WHITESPACE, " ").trim()
            if (wordsText.lowercase(Locale.ROOT) == text.lowercase(Locale.ROOT)) {
                return groupTokens(wordTokens)
            }
        }
        return groupTokens(fallbackTokens(text, startMs, endMs))
    }

    private fun fallbackTokens(
        text: String,
        startMs: Long,
        endMs: Long,
    ): List<TimedToken> {
        val totalLength = text.length
        if (totalLength == 0) return emptyList()
        val durationMs = (endMs - startMs).coerceAtLeast(0L)
        return WORD_WITH_TRAILING_SPACE
            .findAll(text)
            .map { match ->
                val range = match.range
                val tokenStart = startMs + (durationMs * range.first / totalLength)
                val tokenEnd = startMs + (durationMs * (range.last + 1) / totalLength)
                TimedToken(raw = match.value, startMs = tokenStart, endMs = max(tokenStart, tokenEnd))
            }.toList()
    }

    private fun groupTokens(tokens: List<TimedToken>): List<RawLine> {
        val normalizedTokens =
            tokens
                .filter { it.raw.isNotBlank() }
                .flatMap { splitOversizedToken(it) }
        val lines = ArrayList<RawLine>()
        val current = ArrayList<TimedToken>()
        var currentLength = 0

        fun flush() {
            if (current.isEmpty()) return
            val lineText = current.joinToString("") { it.raw }.replace(WHITESPACE, " ").trim()
            if (lineText.isNotEmpty()) {
                val first = current.first()
                val last = current.last()
                lines.add(RawLine(lineText, first.startMs, max(first.startMs, last.endMs)))
            }
            current.clear()
            currentLength = 0
        }
        for (token in normalizedTokens) {
            val tokenText = token.raw.trim()
            if (tokenText.isEmpty()) continue
            val tokenLength = tokenText.length
            if (current.isNotEmpty()) {
                val lineStart = current.first().startMs
                val tooLong = currentLength + 1 + tokenLength > MAX_LINE_CHARS
                val tooSlow = token.endMs - lineStart > MAX_LINE_DURATION_MS
                if (tooLong || tooSlow) flush()
            }
            current.add(token)
            currentLength += if (currentLength == 0) tokenLength else tokenLength + 1
            if (endsSentence(tokenText)) {
                flush()
            } else if (endsComma(tokenText) && currentLength >= MIN_COMMA_SPLIT_CHARS) {
                flush()
            }
        }
        flush()
        return lines
    }

    private fun splitOversizedToken(token: TimedToken): List<TimedToken> {
        val text = token.raw.trim()
        if (text.length <= MAX_LINE_CHARS) return listOf(token)
        val startMs = token.startMs.coerceAtLeast(0L)
        val endMs = max(startMs, token.endMs)
        val durationMs = endMs - startMs
        val chunks = ArrayList<TimedToken>()
        var offset = 0
        while (offset < text.length) {
            val end = (offset + MAX_LINE_CHARS).coerceAtMost(text.length)
            val chunk = text.substring(offset, end)
            val chunkStart = startMs + (durationMs * offset / text.length)
            val chunkEnd = startMs + (durationMs * end / text.length)
            chunks.add(
                TimedToken(
                    raw = if (offset == 0) chunk else " $chunk",
                    startMs = chunkStart,
                    endMs = max(chunkStart, chunkEnd),
                ),
            )
            offset = end
        }
        return chunks
    }

    private fun formatTimed(
        rawLines: List<RawLine>,
        limitMs: Long?,
    ): AiLyricsFormatResult {
        val cleaned = cleanTimedLines(rawLines, limitMs)
        if (cleaned.isEmpty()) return AiLyricsFormatResult.NoSpeech
        val limitCentis = limitMs?.let { it / 10L }
        val lines = ArrayList<AiLyricsLine>(cleaned.size)
        var previousCentis = -1L
        for (line in cleaned) {
            var centis = line.startMs.coerceAtLeast(0L) / 10L
            if (centis <= previousCentis) centis = previousCentis + 1
            if (limitCentis != null && centis > limitCentis) continue
            lines.add(AiLyricsLine(text = line.text, startMs = centis * 10L))
            previousCentis = centis
        }
        if (lines.isEmpty()) return AiLyricsFormatResult.NoSpeech
        return AiLyricsFormatResult.Formatted(AiFormattedLyrics(lines = lines, synchronized = true))
    }

    private fun cleanTimedLines(
        rawLines: List<RawLine>,
        limitMs: Long?,
    ): List<RawLine> {
        val cleaned = ArrayList<RawLine>(rawLines.size)
        var lastFingerprint: String? = null
        var previousStart = -1L
        for (line in rawLines.sortedBy { it.startMs }) {
            val text = line.text.replace(WHITESPACE, " ").trim()
            if (!isSpeechText(text)) continue
            val fingerprint = fingerprint(text)
            if (fingerprint == lastFingerprint) continue
            var startMs = line.startMs.coerceAtLeast(0L)
            if (limitMs != null && startMs >= limitMs) continue
            if (startMs < previousStart) startMs = previousStart
            if (limitMs != null && startMs >= limitMs) continue
            var endMs = max(startMs, line.endMs)
            if (limitMs != null) endMs = endMs.coerceAtMost(limitMs)
            cleaned.add(RawLine(text, startMs, endMs))
            lastFingerprint = fingerprint
            previousStart = startMs
        }
        return cleaned
    }

    private fun formatPlain(rawText: String): AiLyricsFormatResult {
        val lines = ArrayList<AiLyricsLine>()
        var lastFingerprint: String? = null
        val normalized =
            rawText
                .replace("\r\n", "\n")
                .replace('\r', '\n')
        for (rawLine in normalized.lines()) {
            val text = rawLine.replace(WHITESPACE, " ").trim()
            if (!isSpeechText(text)) continue
            val fingerprint = fingerprint(text)
            if (fingerprint == lastFingerprint) continue
            lines.add(AiLyricsLine(text = text, startMs = 0L))
            lastFingerprint = fingerprint
        }
        if (lines.isEmpty()) return AiLyricsFormatResult.NoSpeech
        return AiLyricsFormatResult.Formatted(AiFormattedLyrics(lines = lines, synchronized = false))
    }

    private fun isSpeechText(text: String): Boolean {
        if (text.isBlank()) return false
        if (text.none { it.isLetterOrDigit() }) return false
        val annotation =
            text
                .trim()
                .trim('[', ']', '(', ')')
                .trim()
                .lowercase(Locale.ROOT)
                .replace('_', ' ')
                .replace(WHITESPACE, " ")
        return annotation !in NON_SPEECH_ANNOTATIONS
    }

    private fun fingerprint(text: String): String =
        text
            .lowercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .ifEmpty { text.lowercase(Locale.ROOT) }

    private fun endsSentence(text: String): Boolean {
        val last = text.trimEnd('"', '\'', ')', ']', '»', '”', '’').lastOrNull() ?: return false
        return last in ".!?。！？…"
    }

    private fun endsComma(text: String): Boolean {
        val last = text.trimEnd('"', '\'', ')', ']', '»', '”', '’').lastOrNull() ?: return false
        return last in ",，;；、"
    }

    private fun Double.toMillis(): Long = if (isFinite() && this > 0.0) (this * 1000.0).roundToLong().coerceAtLeast(0L) else 0L

    private fun TranscriptionWord.tokenOrNull(): TimedToken? {
        if (word.isBlank()) return null
        val startMs = startSeconds.toMillis()
        return TimedToken(
            raw = word,
            startMs = startMs,
            endMs = max(startMs, endSeconds.toMillis()),
        )
    }

    private data class TimedToken(
        val raw: String,
        val startMs: Long,
        val endMs: Long,
    )

    private data class RawLine(
        val text: String,
        val startMs: Long,
        val endMs: Long,
    )
}
