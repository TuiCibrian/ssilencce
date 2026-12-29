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
import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/** One user lyric line with an added start time. [needsReview] marks interpolated lines. */
data class AiAlignedLine(
    val text: String,
    val startMs: Long,
    val needsReview: Boolean,
)

sealed interface AiAlignmentOutcome {
    data class Aligned(
        val lines: List<AiAlignedLine>,
        val matchedLines: Int,
        val totalLines: Int,
    ) : AiAlignmentOutcome

    /** The provider returned only text, without segment or word timestamps. */
    data object NoTimestamps : AiAlignmentOutcome

    /** Too few user lines matched the recognized words (or there were no lines/tokens). */
    data object NoMatch : AiAlignmentOutcome
}

/**
 * Aligns the user's plain lyric lines to the word timestamps of a cloud transcription.
 *
 * The user's line text and line order are never modified: only start times are added. Tokens are
 * compared after Unicode normalization (case folded, accents/combining marks stripped, punctuation
 * removed). A bounded global dynamic-programming alignment matches the flattened lyric tokens
 * against the recognized word tokens; a line is reliable when enough of its tokens matched. Runs
 * of unreliable lines are linearly interpolated between reliable neighbours (or between the song
 * boundaries) and flagged for review. Results where fewer than half of the lines matched are
 * rejected with [AiAlignmentOutcome.NoMatch]. All returned times are strictly monotonic
 * centiseconds within the song duration.
 */
object AiLyricsAligner {
    private const val MAX_LYRIC_TOKENS = 2000
    private const val MAX_WORD_TOKENS = 3000
    private const val MAX_TOKENS_PER_LINE = 64
    private const val RELIABLE_MATCH_RATIO = 0.6
    private const val MATCH_SCORE = 2
    private const val MISMATCH_PENALTY = 1
    private const val GAP_PENALTY = 1
    private const val CENTIS_MS = 10L
    private const val TAIL_STEP_CENTIS = 200L
    private const val DIR_DIAGONAL = 0
    private const val DIR_SKIP_LYRIC = 1
    private const val DIR_SKIP_WORD = 2

    private val SEPARATE_SCRIPT_CHARS =
        setOf(
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA,
            Character.UnicodeScript.THAI,
            Character.UnicodeScript.LAO,
            Character.UnicodeScript.KHMER,
            Character.UnicodeScript.MYANMAR,
            Character.UnicodeScript.TIBETAN,
        )

    /** Splits plain lyrics into the non-blank, trimmed lines the sync editor works on. */
    fun plainLines(text: String): List<String> =
        text
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    fun align(
        plainLyrics: String,
        result: TranscriptionResult,
        songDurationMs: Long,
    ): AiAlignmentOutcome {
        val lines = plainLines(plainLyrics)
        if (lines.isEmpty()) return AiAlignmentOutcome.NoMatch
        if (!result.hasTimestamps) return AiAlignmentOutcome.NoTimestamps
        val words = buildWordTokens(result)
        if (words.isEmpty()) return AiAlignmentOutcome.NoMatch

        val lyricTokens = ArrayList<String>()
        val lyricTokenLine = ArrayList<Int>()
        val lineTokenCount = IntArray(lines.size)
        for ((lineIndex, line) in lines.withIndex()) {
            val tokens = normalizeTokens(line).take(MAX_TOKENS_PER_LINE)
            for (token in tokens) {
                if (lyricTokens.size >= MAX_LYRIC_TOKENS) break
                lyricTokens.add(token)
                lyricTokenLine.add(lineIndex)
                lineTokenCount[lineIndex]++
            }
            if (lyricTokens.size >= MAX_LYRIC_TOKENS) break
        }
        if (lyricTokens.isEmpty()) return AiAlignmentOutcome.NoMatch

        val matchedWordForToken = alignTokens(lyricTokens, words)
        val lineMatched = IntArray(lines.size)
        val lineFirstWord = IntArray(lines.size) { -1 }
        for (tokenIndex in lyricTokens.indices) {
            val wordIndex = matchedWordForToken[tokenIndex]
            if (wordIndex < 0) continue
            val lineIndex = lyricTokenLine[tokenIndex]
            lineMatched[lineIndex]++
            if (lineFirstWord[lineIndex] < 0) lineFirstWord[lineIndex] = wordIndex
        }

        val reliable = BooleanArray(lines.size)
        for (lineIndex in lines.indices) {
            val tokenCount = lineTokenCount[lineIndex]
            val matched = lineMatched[lineIndex]
            if (tokenCount <= 0 || matched <= 0) continue
            if (matched.toDouble() / tokenCount < RELIABLE_MATCH_RATIO) continue
            if (tokenCount == 1) {
                val singleToken = normalizeTokens(lines[lineIndex]).firstOrNull() ?: continue
                if (singleToken.length < 2) continue
            }
            reliable[lineIndex] = true
        }
        val matchedLines = reliable.count { it }
        if (matchedLines == 0 || matchedLines * 2 < lines.size) return AiAlignmentOutcome.NoMatch

        val limitCentis: Long? =
            if (songDurationMs > 0L) {
                ((songDurationMs - 1L) / CENTIS_MS).coerceAtLeast(0L)
            } else {
                null
            }
        val centis = LongArray(lines.size)
        val reliableIndices = ArrayList<Int>(matchedLines)
        for (lineIndex in lines.indices) {
            if (reliable[lineIndex]) {
                reliableIndices.add(lineIndex)
                val wordIndex = lineFirstWord[lineIndex].coerceAtLeast(0)
                centis[lineIndex] = (words[wordIndex].startMs.coerceAtLeast(0L) / CENTIS_MS).coerceAtLeast(0L)
            }
        }

        val firstReliable = reliableIndices.first()
        if (firstReliable > 0) {
            val target = centis[firstReliable]
            for (index in 0 until firstReliable) {
                centis[index] = target * index / firstReliable
            }
        }
        for (pairIndex in 0 until reliableIndices.lastIndex) {
            val from = reliableIndices[pairIndex]
            val to = reliableIndices[pairIndex + 1]
            val fromTime = centis[from]
            val toTime = centis[to]
            for (index in from + 1 until to) {
                centis[index] = fromTime + (toTime - fromTime) * (index - from) / (to - from)
            }
        }
        val lastReliable = reliableIndices.last()
        if (lastReliable < lines.lastIndex) {
            val startTime = centis[lastReliable]
            val trailingCount = lines.lastIndex - lastReliable
            val endTime =
                if (limitCentis != null && limitCentis > startTime) {
                    limitCentis
                } else {
                    startTime + TAIL_STEP_CENTIS * (trailingCount + 1)
                }
            for (index in lastReliable + 1..lines.lastIndex) {
                centis[index] = startTime + (endTime - startTime) * (index - lastReliable) / (trailingCount + 1)
            }
        }

        enforceMonotonicWithinDuration(centis, limitCentis)
        val aligned =
            lines.mapIndexed { index, text ->
                AiAlignedLine(
                    text = text,
                    startMs = centis[index] * CENTIS_MS,
                    needsReview = !reliable[index],
                )
            }
        return AiAlignmentOutcome.Aligned(
            lines = aligned,
            matchedLines = matchedLines,
            totalLines = lines.size,
        )
    }

    /** Strictly increasing centisecond starts, bounded by [limitCentis] when the duration is known. */
    private fun enforceMonotonicWithinDuration(
        centis: LongArray,
        limitCentis: Long?,
    ) {
        var previous = -1L
        for (index in centis.indices) {
            var value = centis[index].coerceAtLeast(0L)
            if (value <= previous) value = previous + 1
            centis[index] = value
            previous = value
        }
        if (limitCentis == null) return
        if (centis.last() <= limitCentis) return
        centis[centis.lastIndex] = limitCentis
        for (index in centis.lastIndex - 1 downTo 0) {
            if (centis[index] >= centis[index + 1]) {
                centis[index] = centis[index + 1] - 1
            }
        }
        if (centis[0] < 0L) {
            // More lines than centisecond slots in the declared duration; keep them in range.
            for (index in centis.indices) {
                centis[index] = minOf(index.toLong(), limitCentis.coerceAtLeast(0L))
            }
        }
    }

    private fun alignTokens(
        lyricTokens: List<String>,
        words: List<WordToken>,
    ): IntArray {
        val n = lyricTokens.size
        val m = words.size
        val stride = m + 1
        val directions = ByteArray(((n + 1) * stride + 3) / 4)
        var previous = IntArray(stride) { -it * GAP_PENALTY }
        var current = IntArray(stride)
        for (i in 1..n) {
            current[0] = -i * GAP_PENALTY
            val lyricToken = lyricTokens[i - 1]
            val rowBase = i * stride
            for (j in 1..m) {
                val diagonal =
                    previous[j - 1] +
                        if (lyricToken == words[j - 1].normalized) MATCH_SCORE else -MISMATCH_PENALTY
                val up = previous[j] - GAP_PENALTY
                val left = current[j - 1] - GAP_PENALTY
                var best = diagonal
                var direction = DIR_DIAGONAL
                if (up > best) {
                    best = up
                    direction = DIR_SKIP_LYRIC
                }
                if (left > best) {
                    best = left
                    direction = DIR_SKIP_WORD
                }
                current[j] = best
                setDirection(directions, rowBase + j, direction)
            }
            val swap = previous
            previous = current
            current = swap
        }
        val matches = IntArray(n) { -1 }
        var i = n
        var j = m
        while (i > 0 && j > 0) {
            when (getDirection(directions, i * stride + j)) {
                DIR_DIAGONAL -> {
                    if (lyricTokens[i - 1] == words[j - 1].normalized) matches[i - 1] = j - 1
                    i--
                    j--
                }

                DIR_SKIP_LYRIC -> {
                    i--
                }

                else -> {
                    j--
                }
            }
        }
        return matches
    }

    private fun setDirection(
        directions: ByteArray,
        index: Int,
        direction: Int,
    ) {
        val byteIndex = index ushr 2
        val shift = (index and 3) * 2
        directions[byteIndex] = (directions[byteIndex].toInt() or (direction shl shift)).toByte()
    }

    private fun getDirection(
        directions: ByteArray,
        index: Int,
    ): Int = (directions[index ushr 2].toInt() ushr ((index and 3) * 2)) and 0x3

    private fun buildWordTokens(result: TranscriptionResult): List<WordToken> {
        val fromWords = buildWordTokensFromWords(result)
        if (fromWords.isNotEmpty()) return fromWords
        return buildWordTokensFromSegments(result)
    }

    private fun buildWordTokensFromWords(result: TranscriptionResult): List<WordToken> {
        val rawWords = result.words ?: return emptyList()
        if (rawWords.isEmpty()) return emptyList()
        val tokens = ArrayList<WordToken>()
        for (word in rawWords.sortedBy { it.startSeconds }) {
            val startMs = word.startSeconds.toMillis()
            for (token in normalizeTokens(word.word)) {
                if (tokens.size >= MAX_WORD_TOKENS) return tokens
                tokens.add(WordToken(token, startMs))
            }
        }
        return tokens
    }

    private fun buildWordTokensFromSegments(result: TranscriptionResult): List<WordToken> {
        if (result.segments.isEmpty()) return emptyList()
        val tokens = ArrayList<WordToken>()
        for (segment in result.segments.sortedBy { it.startSeconds }) {
            val startMs = segment.startSeconds.toMillis()
            val endMs = max(startMs, segment.endSeconds.toMillis())
            val segmentTokens = normalizeTokens(segment.text)
            if (segmentTokens.isEmpty()) continue
            val count = segmentTokens.size
            val duration = endMs - startMs
            for ((index, token) in segmentTokens.withIndex()) {
                if (tokens.size >= MAX_WORD_TOKENS) return tokens
                tokens.add(WordToken(token, startMs + duration * index / count))
            }
        }
        return tokens
    }

    private fun normalizeTokens(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val tokens = ArrayList<String>()
        val current = StringBuilder()
        var offset = 0
        while (offset < decomposed.length) {
            val codePoint = decomposed.codePointAt(offset)
            offset += Character.charCount(codePoint)
            val type = Character.getType(codePoint)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            if (!Character.isLetterOrDigit(codePoint)) {
                flushToken(tokens, current)
                continue
            }
            val lower = Character.toLowerCase(codePoint)
            if (isSeparateScript(codePoint)) {
                flushToken(tokens, current)
                tokens.add(String(Character.toChars(lower)).lowercase(Locale.ROOT))
            } else {
                current.appendCodePoint(lower)
            }
        }
        flushToken(tokens, current)
        return tokens
    }

    private fun flushToken(
        tokens: MutableList<String>,
        current: StringBuilder,
    ) {
        if (current.isNotEmpty()) {
            tokens.add(current.toString().lowercase(Locale.ROOT))
            current.setLength(0)
        }
    }

    private fun isSeparateScript(codePoint: Int): Boolean = Character.UnicodeScript.of(codePoint) in SEPARATE_SCRIPT_CHARS

    private fun Double.toMillis(): Long = if (isFinite() && this > 0.0) (this * 1000.0).roundToLong().coerceAtLeast(0L) else 0L

    private data class WordToken(
        val normalized: String,
        val startMs: Long,
    )
}
