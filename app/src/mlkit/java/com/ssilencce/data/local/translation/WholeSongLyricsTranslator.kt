package com.ssilencce.data.local.translation

import android.util.Log
import com.ssilencce.BuildConfig
import java.util.Locale
import kotlin.random.Random

/**
 * Translates a song's lyrics with as few whole-text requests as possible and maps every translated
 * line back to its original position. Blank/instrumental lines never reach the engine and are kept
 * unchanged, so the returned list always has exactly one entry per input line.
 *
 * ML Kit 17.0.3 does not preserve line breaks inside a batched request, so a request is not split
 * by line count. Every non-blank line is framed with two opaque numeric ids: a start id and an end
 * id (for example `[[1]] text [[41]]`). End ids start above the highest start id, so the two roles
 * cannot be confused with each other; source line numbers are not marker candidates because a
 * marker is only accepted inside the chosen frame. The response is mapped strictly by id: a line
 * owns exactly the text bounded by its own start/end pair. When ML Kit relocates the leading id to
 * the end of the translated sentence (which it does with leading bracket tokens), the move is not
 * guessed away: the pair is adjacent and the text immediately before it, bounded by the previous
 * marker, is that line's translation. A pair with text on both sides, or a before-side mapping
 * whose predecessor is unresolved, is ambiguity, as are missing, duplicated, out-of-range or empty
 * ids; no translated text is ever assigned by candidate order or count. Only the affected original
 * lines, plus a small window because a lost id may merge its text into an adjacent segment, are
 * re-requested with a fresh frame. If bounded subset repair still cannot map a line, only that
 * remaining subset uses plain per-line translation. A typical song therefore needs one request and
 * the result stays positionally exact.
 */
internal class WholeSongLyricsTranslator(
    private val translateText: suspend (String) -> String,
) {
    /** Number of engine requests issued by the last [translate] call. */
    var callCount: Int = 0
        private set

    suspend fun translate(lines: List<String>): List<String> {
        callCount = 0
        if (lines.isEmpty()) return lines
        val translatableIndices = lines.indices.filter { lines[it].isNotBlank() }
        if (translatableIndices.isEmpty()) return lines

        val result = lines.toMutableList()
        var chunkStart = 0
        while (chunkStart < translatableIndices.size) {
            var chunkEnd = chunkStart
            var characters = 0
            while (chunkEnd < translatableIndices.size) {
                val line = lines[translatableIndices[chunkEnd]]
                val added =
                    line.length + MARKED_LINE_RESERVE + if (chunkEnd > chunkStart) 1 else 0
                if (chunkEnd > chunkStart && characters + added > MAX_REQUEST_CHARS) break
                characters += added
                chunkEnd++
            }
            val chunkIndices = translatableIndices.subList(chunkStart, chunkEnd)
            translateChunk(lines, chunkIndices).forEachIndexed { offset, translated ->
                result[chunkIndices[offset]] = translated
            }
            chunkStart = chunkEnd
        }
        return result
    }

    private suspend fun translateChunk(
        lines: List<String>,
        chunkIndices: List<Int>,
    ): List<String> {
        if (chunkIndices.size == 1) {
            return listOf(request(lines[chunkIndices.first()]).trim())
        }

        val primary = translateFrame(lines, chunkIndices, attempt = 0)
        val resolved = arrayOfNulls<String>(chunkIndices.size)
        primary.translations.forEach { (position, text) -> resolved[position] = text }
        if (primary.ambiguous.isEmpty()) {
            return resolved.mapIndexed { position, text ->
                text ?: lines[chunkIndices[position]]
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(
                TAG,
                "Whole-song markers ambiguous for ${primary.ambiguous.size} of " +
                    "${chunkIndices.size} line(s) after ${primary.markerCount} marker " +
                    "candidate(s); repairing only that subset",
            )
        }

        var unresolved = primary.ambiguous
        var repairAttempt = 1
        while (unresolved.size > 1 && repairAttempt <= MAX_GROUPED_REPAIR_ATTEMPTS) {
            val targets = unresolved.sorted()
            val repair =
                translateFrame(
                    lines,
                    targets.map { chunkIndices[it] },
                    attempt = repairAttempt,
                )
            repair.translations.forEach { (position, text) -> resolved[targets[position]] = text }
            unresolved = repair.ambiguous.map { targets[it] }.toSet()
            repairAttempt++
            if (unresolved.isEmpty() && BuildConfig.DEBUG) {
                Log.d(
                    TAG,
                    "Whole-song subset repair resolved ${targets.size} ambiguous line(s)",
                )
            }
        }

        if (unresolved.isNotEmpty()) {
            if (BuildConfig.DEBUG) {
                Log.d(
                    TAG,
                    "Whole-song subset repair still ambiguous for ${unresolved.size} line(s); " +
                        "using plain per-line translation for the remainder",
                )
            }
            for (position in unresolved) {
                resolved[position] = request(lines[chunkIndices[position]]).trim()
            }
        }

        return resolved.mapIndexed { position, text ->
            text ?: lines[chunkIndices[position]]
        }
    }

    private data class FrameAttempt(
        val translations: Map<Int, String>,
        val ambiguous: Set<Int>,
        val markerCount: Int,
    )

    private data class ParsedMarker(
        val range: IntRange,
        val number: Int,
    )

    private data class MarkedLine(
        val request: String,
        val addedTerminator: Boolean,
    )

    private data class MarkerFrame(
        val open: String,
        val close: String,
        val tag: String? = null,
        val acceptSingleBrackets: Boolean = true,
    ) {
        val openChar: Char = open.first()
        val closeChar: Char = close.first()
    }

    /**
     * Sends one framed request for [indices] and returns the safely resolved translations plus the
     * positions that need repair. Each line is bounded by its own start/end id pair; the frame is
     * chosen from the original text so that its brackets cannot be confused with lyric content.
     */
    private suspend fun translateFrame(
        lines: List<String>,
        indices: List<Int>,
        attempt: Int,
    ): FrameAttempt {
        val frame = chooseFrame(lines, indices, attempt)
        val sourceLines = indices.map { lines[it] }
        val markedLines =
            sourceLines.mapIndexed { position, source ->
                markedLineFor(
                    startNumber = position + 1,
                    endNumber = sourceLines.size + position + 1,
                    text = source,
                    frame = frame,
                )
            }
        val response = request(markedLines.joinToString("\n") { it.request })
        val markers = findMarkers(response, frame)
        if (markers.isEmpty()) {
            return FrameAttempt(emptyMap(), indices.indices.toSet(), 0)
        }

        val startMarkers = mutableMapOf<Int, MutableList<ParsedMarker>>()
        val endMarkers = mutableMapOf<Int, MutableList<ParsedMarker>>()
        var hasOutOfRangeMarker = false
        for (marker in markers) {
            when (marker.number) {
                in 1..sourceLines.size -> {
                    startMarkers.getOrPut(marker.number) { mutableListOf() } += marker
                }

                in sourceLines.size + 1..2 * sourceLines.size -> {
                    endMarkers.getOrPut(marker.number - sourceLines.size) { mutableListOf() } +=
                        marker
                }

                else -> {
                    hasOutOfRangeMarker = true
                }
            }
        }
        if (hasOutOfRangeMarker) {
            // A marker that does not belong to this frame could be a corrupted id; never guess.
            return FrameAttempt(emptyMap(), indices.indices.toSet(), markers.size)
        }

        val ordered = markers.sortedBy { it.range.first }
        val orderByRange = ordered.withIndex().associate { it.value.range to it.index }
        val resolved = mutableMapOf<Int, String>()
        val ambiguous = mutableSetOf<Int>()
        val mappedBefore = BooleanArray(sourceLines.size)

        for (position in sourceLines.indices) {
            val starts = startMarkers[position + 1]
            val ends = endMarkers[position + 1]
            if (starts?.size != 1 || ends?.size != 1) {
                ambiguous += position
                continue
            }
            val startMarker = starts.first()
            val endMarker = ends.first()
            val startIsFirst = startMarker.range.first <= endMarker.range.first
            val low = if (startIsFirst) startMarker else endMarker
            val high = if (startIsFirst) endMarker else startMarker
            val lowIndex = orderByRange[low.range]
            val highIndex = orderByRange[high.range]
            if (lowIndex == null || highIndex == null) {
                ambiguous += position
                continue
            }
            if (highIndex - lowIndex != 1) {
                // Another id lies between the pair, so the pair does not bound one line.
                ambiguous += position
                continue
            }

            val between =
                cleanFrameText(response.substring(low.range.last + 1, high.range.first))
            val beforeStart = if (lowIndex > 0) ordered[lowIndex - 1].range.last + 1 else 0
            val before = cleanFrameText(response.substring(beforeStart, low.range.first))
            val addedTerminator = markedLines[position].addedTerminator
            val betweenHasContent = hasCandidateContent(between)

            if (!startIsFirst) {
                // The end id came before the start id. Only an adjacent pair is safe: the
                // leading id was appended after the text. Text between reversed ids could be
                // a partial segment, so it is ambiguity rather than a guess.
                if (betweenHasContent || !hasCandidateContent(before)) {
                    ambiguous += position
                    continue
                }
                val text = cleanTranslatedText(before, addedTerminator)
                if (text.isEmpty()) {
                    ambiguous += position
                } else {
                    resolved[position] = text
                    mappedBefore[position] = true
                }
                continue
            }

            val candidate =
                when {
                    betweenHasContent -> {
                        if (hasCandidateContent(before)) {
                            // The start id moved into the middle of the line: neither side is
                            // the complete translation, so this line needs repair.
                            ambiguous += position
                            continue
                        }
                        between
                    }

                    hasCandidateContent(before) -> {
                        mappedBefore[position] = true
                        before
                    }

                    else -> {
                        ambiguous += position
                        continue
                    }
                }
            val text = cleanTranslatedText(candidate, addedTerminator)
            if (text.isEmpty()) {
                ambiguous += position
            } else {
                resolved[position] = text
            }
        }

        for (position in 0 until sourceLines.size - 1) {
            val current = resolved[position] ?: continue
            val next = resolved[position + 1] ?: continue
            if (comparableText(sourceLines[position]) == comparableText(sourceLines[position + 1])) {
                continue
            }
            if (comparableText(current) == comparableText(next)) {
                ambiguous += position
                ambiguous += position + 1
            }
        }

        // A line mapped from the text before its id pair relies on that segment not belonging to
        // the previous line. If the previous line is unresolved, its text could have been moved
        // after its pair and would be claimed here, so this line is ambiguity as well. This
        // propagates only while the frame is mapped from the "before" side, never for a line
        // bounded by both of its own ids.
        for (position in 1 until sourceLines.size) {
            if (mappedBefore[position] && position - 1 in ambiguous) {
                ambiguous += position
            }
        }

        if (ambiguous.isEmpty()) {
            return FrameAttempt(resolved, emptySet(), markers.size)
        }
        val expanded = expandAmbiguous(ambiguous, sourceLines.size)
        resolved.keys.removeAll(expanded)
        return FrameAttempt(resolved, expanded, markers.size)
    }

    /**
     * A lost marker can merge the next source line into the adjacent translated segment, so the
     * original lines around an ambiguous id are re-requested as well. This only selects source text
     * for the repair request; it never copies translated text into a slot.
     */
    private fun expandAmbiguous(
        ambiguous: Set<Int>,
        count: Int,
    ): Set<Int> =
        ambiguous
            .flatMap { position -> (position - REPAIR_WINDOW..position + REPAIR_WINDOW) }
            .filter { it in 0 until count }
            .toSet()

    private fun findMarkers(
        response: String,
        frame: MarkerFrame,
    ): List<ParsedMarker> =
        markerRegexFor(frame)
            .findAll(response)
            .mapNotNull { match ->
                val openCount = match.value.count { it == frame.openChar }
                val closeCount = match.value.count { it == frame.closeChar }
                if (frame.tag == null) {
                    if (openCount + closeCount == 0) return@mapNotNull null
                    if (!frame.acceptSingleBrackets && openCount < 2 && closeCount < 2) {
                        return@mapNotNull null
                    }
                }
                val number = markerNumber(match.groupValues[1]) ?: return@mapNotNull null
                ParsedMarker(match.range, number)
            }.toList()

    /**
     * The frame is deliberately bracketed and numeric so ML Kit copies it as a non-translatable
     * token. A family whose bracket characters already appear in the source is skipped, and
     * single-bracket acceptance is disabled when the source contains a bracketed number in that
     * family. Each repair attempt starts from the next family when possible, so a repeated
     * corruption is not normally re-requested with the identical frame.
     */
    private fun chooseFrame(
        lines: List<String>,
        indices: List<Int>,
        attempt: Int,
    ): MarkerFrame {
        for (offset in FRAME_PAIRS.indices) {
            val (open, close) = FRAME_PAIRS[(attempt + offset) % FRAME_PAIRS.size]
            if (indices.any { lines[it].contains(open) || lines[it].contains(close) }) continue
            val tokenRegex = numericTokenRegex(open, close)
            val hasNumericToken = indices.any { tokenRegex.containsMatchIn(lines[it]) }
            return MarkerFrame(
                open = open,
                close = close,
                acceptSingleBrackets = !hasNumericToken,
            )
        }
        return MarkerFrame(
            open = "[[",
            close = "]]",
            tag = newNonce(lines, indices),
        )
    }

    private fun numericTokenRegex(
        open: String,
        close: String,
    ): Regex =
        Regex(
            repeatLiteral(open.first()) +
                MARKER_SPACE +
                "\\p{Nd}{1,4}" +
                MARKER_SPACE +
                repeatLiteral(close.first()),
        )

    private fun markerRegexFor(frame: MarkerFrame): Regex {
        val tagPart =
            frame.tag?.let { tag ->
                Regex.escape(tag) + MARKER_SPACE + "[:#\\-–—]?" + MARKER_SPACE
            } ?: ""
        return Regex(
            optionalLiteral(frame.openChar) +
                MARKER_SPACE +
                tagPart +
                "(\\p{Nd}{1,4})" +
                MARKER_SPACE +
                optionalLiteral(frame.closeChar),
            RegexOption.IGNORE_CASE,
        )
    }

    private fun repeatLiteral(character: Char): String = "(?:${Regex.escape(character.toString())}){1,2}"

    private fun optionalLiteral(character: Char): String = "(?:${Regex.escape(character.toString())}){0,2}"

    private fun newNonce(
        lines: List<String>,
        indices: List<Int>,
    ): String {
        repeat(MAX_NONCE_ATTEMPTS) {
            val candidate =
                buildString {
                    append(NONCE_PREFIX)
                    repeat(NONCE_LENGTH - NONCE_PREFIX.length) {
                        append(NONCE_ALPHABET[Random.nextInt(NONCE_ALPHABET.length)])
                    }
                }
            if (indices.none { lines[it].contains(candidate, ignoreCase = true) }) {
                return candidate
            }
        }
        return NONCE_PREFIX + NONCE_ALPHABET.take(NONCE_LENGTH - NONCE_PREFIX.length)
    }

    private fun markedLineFor(
        startNumber: Int,
        endNumber: Int,
        text: String,
        frame: MarkerFrame,
    ): MarkedLine {
        val addedTerminator = !endsWithTerminalPunctuation(text)
        val start = markerText(frame, startNumber)
        val end = markerText(frame, endNumber)
        return MarkedLine(
            request = "$start $text $end" + if (addedTerminator) "." else "",
            addedTerminator = addedTerminator,
        )
    }

    private fun markerText(
        frame: MarkerFrame,
        number: Int,
    ): String =
        buildString {
            append(frame.open)
            frame.tag?.let { append(it).append(':') }
            append(number)
            append(frame.close)
        }

    /**
     * A sentence terminator makes ML Kit translate each framed line on its own instead of one long
     * repeated block. Lines that already end with punctuation (optionally followed by a closing
     * quote or bracket) need no extra terminator.
     */
    private fun endsWithTerminalPunctuation(text: String): Boolean {
        var end = text.length
        while (end > 0 && (text[end - 1].isWhitespace() || text[end - 1] in CLOSING_MARKS)) end--
        return end > 0 && text[end - 1] in TERMINAL_PUNCTUATION
    }

    private fun cleanTranslatedText(
        raw: String,
        addedTerminator: Boolean,
    ): String {
        val text = cleanSegment(raw)
        if (!addedTerminator) return text
        return text
            .removeSuffix(".")
            .removeSuffix("。")
            .removeSuffix("．")
            .trimEnd()
    }

    private fun comparableText(raw: String): String =
        cleanSegment(raw)
            .trimEnd('.', '。', '．', '!', '?', '…')
            .lowercase(Locale.ROOT)
            .filterNot { it.isWhitespace() }

    private fun markerNumber(raw: String): Int? {
        var value = 0
        for (character in raw) {
            val digit = Character.digit(character, 10)
            if (digit < 0) return null
            value = value * 10 + digit
        }
        return value
    }

    /** Drops surrounding whitespace and invisible characters left around a marker. */
    private fun cleanSegment(raw: String): String =
        raw
            .trim()
            .trim('\u200B', '\u200C', '\u200D', '\uFEFF')
            .trimStart(':', '：')
            .trim()

    /**
     * Removes the sentence terminator that belongs to the previous framed line when ML Kit put it
     * at the start of the next segment. At most one appended period is dropped, so real leading
     * punctuation in the translated line is preserved.
     */
    private fun cleanFrameText(raw: String): String {
        val text = cleanSegment(raw)
        if (text.isEmpty() || text[0] !in APPENDED_TERMINATOR) return text
        val withoutPeriod = text.substring(1).trimStart()
        return if (withoutPeriod.isEmpty()) text else withoutPeriod
    }

    /**
     * True when the text could be a translated line rather than only the appended separator.
     * Punctuation-only fragments are not accepted as a line translation.
     */
    private fun hasCandidateContent(text: String): Boolean =
        text
            .trim()
            .trim { it in TERMINAL_PUNCTUATION || it in CLOSING_MARKS }
            .trim()
            .isNotEmpty()

    private suspend fun request(text: String): String {
        callCount++
        return translateText(text)
    }

    private companion object {
        /**
         * Conservative per-request budget: keeps a typical song (even 40+ lines) in a single
         * request while staying safely below the on-device engine's input limit. The reserve
         * covers both frame ids, the appended sentence terminator and the separating newline.
         */
        const val MAX_REQUEST_CHARS = 4000
        const val MARKED_LINE_RESERVE = 32

        /** Two grouped subset repairs, each with a fresh frame family; then plain fallback. */
        const val MAX_GROUPED_REPAIR_ATTEMPTS = 2

        /** Neighbourhood re-requested around an ambiguous id because its text may have merged. */
        const val REPAIR_WINDOW = 2

        const val MAX_NONCE_ATTEMPTS = 8
        const val NONCE_LENGTH = 5
        const val NONCE_PREFIX = "q"
        const val NONCE_ALPHABET = "bcdfghjklmnpqrstvwxyz"

        /** Closing punctuation skipped when deciding whether a line already ends a sentence. */
        const val CLOSING_MARKS = "\"'”’)]}»"
        const val TERMINAL_PUNCTUATION = ".!?…。！？"

        /** Terminators the translator itself may add after a framed line. */
        const val APPENDED_TERMINATOR = ".。．"

        /** Digits and whitespace between the frame characters, including invisible characters. */
        const val MARKER_SPACE = "[\\s\\u00A0\\u200B\\u200C\\u200D\\uFEFF]*"

        /** Bracket families that are copied by ML Kit and are not source lyric content. */
        val FRAME_PAIRS =
            listOf(
                "[[" to "]]",
                "【【" to "】】",
                "⟦⟦" to "⟧⟧",
            )

        const val TAG = "LyricsTranslation"
    }
}
