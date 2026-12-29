package com.ssilencce.coil.util

import coil3.size.Size
import coil3.size.pxOrElse

/** Fallback for requests that don't resolve to a pixel size (for example Size.ORIGINAL). */
const val DEFAULT_COVER_PIXELS = 1024

/** Upper bound for generated covers; larger views reuse the 1024 px image. */
const val MAX_GENERATED_COVER_PIXELS = DEFAULT_COVER_PIXELS

private const val MIN_COVER_PIXELS = 72
private const val SAFETY_MAX_PIXELS = 4096

/**
 * Largest side, in pixels, that the current request will draw. Covers are generated/decoded at
 * this size so high-density screens stay crisp without building an oversized bitmap.
 */
fun Size.requestedPixels(): Int {
    val widthPx = width.pxOrElse { 0 }
    val heightPx = height.pxOrElse { 0 }
    val requested =
        when {
            widthPx <= 0 && heightPx <= 0 -> DEFAULT_COVER_PIXELS
            widthPx <= 0 -> heightPx
            heightPx <= 0 -> widthPx
            else -> maxOf(widthPx, heightPx)
        }
    return requested.coerceIn(MIN_COVER_PIXELS, SAFETY_MAX_PIXELS)
}
