package com.ssilencce.core.model.edits

import kotlin.math.sin

/** What the image editor exports. Image keeps the original PNG behaviour. */
enum class EditExportFormat {
    Image,
    Video,
    Gif,
}

/** Where the moving background of a video export comes from. */
enum class EditVideoSource {
    /** Animate the selected template (karaoke progression or cover loop). */
    Template,

    /** Use the song's optional MP4/WebM clip as the moving background. */
    SongVideo,
}

/** Output limits shared by the editor, the encoding exporters and the UI hints. */
object EditExportLimits {
    const val MAX_VIDEO_MS = 60_000L
    const val MAX_GIF_MS = 10_000L
    const val MAX_GIF_BYTES = 8L * 1024L * 1024L
    const val VIDEO_FRAME_RATE = 30
    const val DEFAULT_VIDEO_MS = 15_000L
    const val MIN_CLIP_MS = 500L
    const val AAC_SAMPLE_RATE = 48_000
    const val AAC_BITRATE = 192_000
    const val VIDEO_BITS_PER_PIXEL_FRAME = 0.19f
    const val COVER_LOOP_TURN_MS = 6_000L
    const val COVER_LOOP_ZOOM_MS = 8_000L
    const val COVER_LOOP_ZOOM = 0.035f
}

/** Per-frame values the card renderer applies to its Karaoke and Cover loop templates. */
data class EditAnimationFrame(
    val karaokeLine: Int = 0,
    val karaokeProgress: Float = 1f,
    val coverLoopRotation: Float = 0f,
    val coverLoopZoom: Float = 1f,
)

/**
 * Maps an elapsed time of an exported clip to the template animation values.
 *
 * Karaoke gives every selected line an equal share of the clip and fills the palette bar of the
 * active line. Cover loop turns the segmented ring once every
 * [EditExportLimits.COVER_LOOP_TURN_MS] and gently zooms the circular cover. The other templates
 * stay still, exactly as their PNG export.
 */
fun animationFrameAt(
    template: EditTemplate,
    elapsedMs: Long,
    durationMs: Long,
    lineCount: Int,
): EditAnimationFrame {
    val elapsed = elapsedMs.coerceAtLeast(0L)
    return when (template) {
        EditTemplate.Karaoke -> {
            if (lineCount <= 0) {
                EditAnimationFrame()
            } else {
                val safeDuration = durationMs.coerceAtLeast(1L)
                val perLine = safeDuration.toDouble() / lineCount
                val index = (elapsed / perLine).toInt().coerceIn(0, lineCount - 1)
                val progress = ((elapsed - index * perLine) / perLine).toFloat().coerceIn(0f, 1f)
                EditAnimationFrame(
                    karaokeLine = index,
                    karaokeProgress = progress,
                )
            }
        }

        EditTemplate.CoverLoop -> {
            val turnPhase =
                (elapsed % EditExportLimits.COVER_LOOP_TURN_MS).toFloat() /
                    EditExportLimits.COVER_LOOP_TURN_MS
            val zoomPhase =
                (elapsed % EditExportLimits.COVER_LOOP_ZOOM_MS).toFloat() /
                    EditExportLimits.COVER_LOOP_ZOOM_MS
            EditAnimationFrame(
                coverLoopRotation = turnPhase * 360f,
                coverLoopZoom =
                    1f +
                        EditExportLimits.COVER_LOOP_ZOOM *
                        (0.5f + 0.5f * sin(zoomPhase * 2f * Math.PI.toFloat())),
            )
        }

        EditTemplate.Card,
        EditTemplate.Minimal,
        EditTemplate.Recap,
        -> {
            EditAnimationFrame()
        }
    }
}
