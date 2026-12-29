package com.ssilencce.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/** Shared navigation motion of the Aurora shell: 260 ms FastOutSlowIn. */
const val AURORA_NAVIGATION_ANIMATION_MS = 260

/**
 * Short fade for replacing a screen's content set (for example the queue list when the shown
 * queue changes). Deliberately under 150 ms and fade-only: no slide and no placement motion.
 */
const val AURORA_CONTENT_SWAP_ANIMATION_MS = 140

val AuroraNavigationEasing = CubicBezierEasing(.4f, 0f, .2f, 1f)

fun <T> auroraNavigationTween(delayMillis: Int = 0): TweenSpec<T> =
    tween(
        durationMillis = AURORA_NAVIGATION_ANIMATION_MS,
        delayMillis = delayMillis,
        easing = AuroraNavigationEasing,
    )

fun <T> auroraContentSwapTween(): TweenSpec<T> =
    tween(
        durationMillis = AURORA_CONTENT_SWAP_ANIMATION_MS,
        easing = AuroraNavigationEasing,
    )
