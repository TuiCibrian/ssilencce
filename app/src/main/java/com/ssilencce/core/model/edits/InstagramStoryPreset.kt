package com.ssilencce.core.model.edits

import java.util.Locale

/**
 * Resolution of the 20-second Instagram Story preset applied when the editor shares an edit to
 * Stories.
 *
 * Instagram's direct `ADD_TO_STORY` hand-over only accepts videos up to 20 s. The preset keeps a
 * user range that already fits, otherwise it looks for a repeated lyric line (the chorus hook)
 * using the synced line starts and places the window around it. A user range longer than 20 s is
 * not silently shortened: the caller exports it in full and offers a manual Instagram upload.
 */
object InstagramStoryPreset {
    const val DURATION_MS = 20_000L

    private const val CHORUS_SKIP_FRACTION = 0.15f
    private const val CHORUS_LEAD_IN_MS = 3_000L
    private const val FALLBACK_FRACTION = 0.30f
    private const val MIN_REPEATED_LINE_LENGTH = 3

    /** One synced lyric line with its start time. */
    data class TimedLine(
        val text: String,
        val startMs: Long,
    )

    sealed interface Plan {
        /** A 20 s (or shorter) window that can be handed to Instagram directly. */
        data class Direct(
            val startMs: Long,
            val durationMs: Long,
        ) : Plan

        /** The explicit user range is longer than 20 s: export it and upload manually. */
        data object ManualUpload : Plan
    }

    fun resolve(
        songDurationMs: Long,
        audioStartMs: Long,
        audioEndMs: Long,
        lines: List<TimedLine>,
    ): Plan {
        val duration = songDurationMs.coerceAtLeast(0L)
        if (duration == 0L) {
            return Plan.Direct(0L, EditExportLimits.DEFAULT_VIDEO_MS)
        }
        val rangeStart = audioStartMs.coerceIn(0L, duration)
        val rangeEnd = audioEndMs.coerceIn(rangeStart, duration)
        val rangeLength = rangeEnd - rangeStart
        val userRange =
            rangeLength >= EditExportLimits.MIN_CLIP_MS &&
                (rangeStart > 0L || (rangeEnd in 1L until duration))
        if (userRange) {
            return if (rangeLength <= DURATION_MS) {
                Plan.Direct(rangeStart, rangeLength)
            } else {
                Plan.ManualUpload
            }
        }
        if (duration in 1L..DURATION_MS) {
            return Plan.Direct(0L, duration.coerceAtLeast(EditExportLimits.MIN_CLIP_MS))
        }
        val maxStart = (duration - DURATION_MS).coerceAtLeast(0L)
        val chorusStart =
            chorusStart(duration, lines)
                .coerceIn(0L, maxStart)
        return Plan.Direct(chorusStart, DURATION_MS.coerceAtMost(duration.coerceAtLeast(1L)))
    }

    /**
     * Finds the start of the most repeated lyric line after the intro and backs up a short lead-in
     * so the window includes the instrumental lift before the chorus. Falls back to the first line
     * near 30% of the song or to the 30% mark itself when there are no usable timings.
     */
    private fun chorusStart(
        durationMs: Long,
        lines: List<TimedLine>,
    ): Long {
        val maxStart = (durationMs - DURATION_MS).coerceAtLeast(0L)
        val skipBefore = (durationMs * CHORUS_SKIP_FRACTION).toLong()
        val timed = lines.filter { it.startMs in 0L until durationMs && it.text.isNotBlank() }
        val repeated =
            timed
                .groupBy { normalize(it.text) }
                .filterKeys { it.length >= MIN_REPEATED_LINE_LENGTH }
                .filterValues { it.size >= 2 }
        val hook =
            repeated.values
                .sortedWith(
                    compareByDescending<List<TimedLine>> { it.size }
                        .thenBy { occurrences -> occurrences.first().startMs },
                ).firstOrNull()
        val hookOccurrences = hook?.sortedBy { it.startMs }.orEmpty()
        val chorusLine =
            hookOccurrences.firstOrNull { it.startMs >= skipBefore }
                ?: hookOccurrences.lastOrNull()
        if (chorusLine != null) {
            return (chorusLine.startMs - CHORUS_LEAD_IN_MS).coerceIn(0L, maxStart)
        }
        val nearThirtyPercent = timed.firstOrNull { it.startMs >= durationMs * FALLBACK_FRACTION }
        if (nearThirtyPercent != null) {
            return (nearThirtyPercent.startMs - CHORUS_LEAD_IN_MS).coerceIn(0L, maxStart)
        }
        return (durationMs * FALLBACK_FRACTION).toLong().coerceIn(0L, maxStart)
    }

    private fun normalize(text: String): String =
        text
            .trim()
            .lowercase(Locale.ROOT)
            .replace(PUNCTUATION_OR_SPACE, " ")
            .trim()

    private val PUNCTUATION_OR_SPACE = Regex("[\\p{Punct}\\s]+")
}
