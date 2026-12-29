package com.ssilencce.core.model.video

import kotlinx.serialization.Serializable

/**
 * Persisted crop/scale for one song clip in one display mode.
 *
 * [scale] is the user zoom on top of the centered fill crop (1x..4x). [offsetX]/[offsetY] are the
 * center offsets normalized to the maximum pan range at the current zoom (-1..1), so the crop is
 * independent of the view size and of the device orientation.
 */
@Serializable
data class SongVideoTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    fun sanitized(): SongVideoTransform =
        SongVideoTransform(
            scale = scale.takeIf { it.isFinite() }?.coerceIn(MIN_SCALE, MAX_SCALE) ?: 1f,
            offsetX = offsetX.takeIf { it.isFinite() }?.coerceIn(-1f, 1f) ?: 0f,
            offsetY = offsetY.takeIf { it.isFinite() }?.coerceIn(-1f, 1f) ?: 0f,
        )

    fun isIdentity(): Boolean {
        val clean = sanitized()
        return clean.scale == 1f && clean.offsetX == 0f && clean.offsetY == 0f
    }

    companion object {
        const val MIN_SCALE = 1f
        const val MAX_SCALE = 4f

        val Identity = SongVideoTransform()
    }
}

/**
 * Per-song song-video preferences stored next to the clip store.
 *
 * [displayMode] is null when the song follows the global preference; otherwise it stores a
 * [SongVideoDisplayMode] name. Transforms are kept separately for In cover and Fullscreen
 * background because the two target aspect ratios differ.
 */
@Serializable
data class SongVideoConfig(
    val showVideo: Boolean = true,
    val displayMode: String? = null,
    val inCover: SongVideoTransform = SongVideoTransform.Identity,
    val fullscreen: SongVideoTransform = SongVideoTransform.Identity,
) {
    fun sanitized(): SongVideoConfig =
        SongVideoConfig(
            showVideo = showVideo,
            displayMode = displayMode?.let { parseDisplayMode(it)?.name },
            inCover = inCover.sanitized(),
            fullscreen = fullscreen.sanitized(),
        )

    fun requestedDisplayMode(): SongVideoDisplayMode? = displayMode?.let(::parseDisplayMode)

    fun effectiveDisplayMode(global: SongVideoDisplayMode): SongVideoDisplayMode = requestedDisplayMode() ?: global

    fun transformFor(mode: SongVideoDisplayMode): SongVideoTransform =
        when (mode) {
            SongVideoDisplayMode.InCover -> inCover
            SongVideoDisplayMode.FullscreenBackground -> fullscreen
        }.sanitized()

    fun withTransform(
        mode: SongVideoDisplayMode,
        transform: SongVideoTransform,
    ): SongVideoConfig {
        val clean = transform.sanitized()
        return when (mode) {
            SongVideoDisplayMode.InCover -> copy(inCover = clean)
            SongVideoDisplayMode.FullscreenBackground -> copy(fullscreen = clean)
        }
    }

    fun isDefault(): Boolean {
        val clean = sanitized()
        return clean.showVideo &&
            clean.displayMode == null &&
            clean.inCover.isIdentity() &&
            clean.fullscreen.isIdentity()
    }

    companion object {
        val Default = SongVideoConfig()

        private fun parseDisplayMode(value: String): SongVideoDisplayMode? = SongVideoDisplayMode.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

/**
 * Axis scales that turn the TextureView/GIF default fill into a centered fill crop at the given
 * video/view aspect ratios. Only the overflowing axis is scaled.
 */
fun centerCropAxisScales(
    videoAspect: Float,
    viewAspect: Float,
): Pair<Float, Float> {
    if (!videoAspect.isFinite() || videoAspect <= 0f || !viewAspect.isFinite() || viewAspect <= 0f) {
        return 1f to 1f
    }
    return when {
        videoAspect > viewAspect -> (videoAspect / viewAspect) to 1f
        videoAspect < viewAspect -> 1f to (viewAspect / videoAspect)
        else -> 1f to 1f
    }
}

/**
 * Maximum pan in view pixels for a transform on a view of the given size and a video of
 * [videoAspect]. Uses the same fill-crop geometry as [SongVideoView].
 */
fun SongVideoTransform.maxPanPx(
    viewWidth: Float,
    viewHeight: Float,
    videoAspect: Float,
): Pair<Float, Float> {
    if (viewWidth <= 0f || viewHeight <= 0f || !videoAspect.isFinite() || videoAspect <= 0f) {
        return 0f to 0f
    }
    val clean = sanitized()
    val viewAspect = viewWidth / viewHeight
    val (baseScaleX, baseScaleY) = centerCropAxisScales(videoAspect, viewAspect)
    val contentWidth = viewWidth * baseScaleX * clean.scale
    val contentHeight = viewHeight * baseScaleY * clean.scale
    return ((contentWidth - viewWidth) / 2f).coerceAtLeast(0f) to
        ((contentHeight - viewHeight) / 2f).coerceAtLeast(0f)
}
