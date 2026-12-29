/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.feedback

import android.content.Context
import android.content.res.Resources
import android.widget.FrameLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.ui.component.base.AbsSlidingMusicPanelActivity
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.ui.theme.auroraNavigationTween
import com.ssilencce.util.Preferences
import kotlinx.coroutines.channels.Channel
import kotlin.math.roundToInt

/**
 * Queue of feedback messages owned by one visible host. Enqueuing deduplicates identical pending
 * messages and bounds the backlog; actions run only after the user taps the snackbar action.
 */
internal class FeedbackSink {
    private val messages = Channel<FeedbackMessage>(Channel.UNLIMITED)
    private val pending = mutableListOf<FeedbackMessage>()
    private var released = false

    fun enqueue(message: FeedbackMessage) {
        if (released) return
        if (pending.any { it.text.sameAs(message.text) }) return
        if (pending.size >= MAX_PENDING && message.action == null) return
        pending.add(message)
        if (messages.trySend(message).isFailure) {
            pending.remove(message)
        }
    }

    suspend fun deliver(onShow: suspend (FeedbackMessage) -> Boolean) {
        for (message in messages) {
            val performed = runCatching { onShow(message) }.getOrDefault(false)
            pending.remove(message)
            if (performed) {
                runCatching { message.action?.invoke() }
            }
        }
    }

    fun release() {
        if (released) return
        released = true
        messages.close()
        pending.clear()
    }

    private companion object {
        const val MAX_PENDING = 5
    }
}

/** Transparent Compose host attached to the active activity window. */
internal class AuroraSnackbarOverlay(
    context: Context,
    shellActivity: AbsSlidingMusicPanelActivity? = null,
) : FrameLayout(context) {
    private val sink = FeedbackSink()
    private val composeView = ComposeView(context)

    init {
        clipChildren = false
        addView(
            composeView,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT,
            ),
        )
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        composeView.setContent {
            SsilencceTheme {
                AuroraFeedbackHost(
                    sink = sink,
                    modifier = Modifier.fillMaxSize(),
                    useWindowBaseline = true,
                    shellActivity = shellActivity,
                )
            }
        }
    }

    fun enqueue(message: FeedbackMessage) {
        sink.enqueue(message)
    }

    fun release() {
        sink.release()
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
    }
}

/**
 * Registers a feedback sink for the current Compose dialog/sheet window and renders its snackbar
 * inside that window. While composed it is the topmost feedback host, so messages never render
 * behind a modal. [useWindowBaseline] adds the window navigation-bar/IME inset for full-screen
 * dialog hosts; card/sheet hosts are positioned relative to their own bottom and anchors instead.
 */
@Composable
internal fun AuroraFeedbackWindowHost(
    modifier: Modifier = Modifier,
    useWindowBaseline: Boolean = false,
) {
    val sink = remember { FeedbackSink() }
    DisposableEffect(sink) {
        FeedbackHostRegistry.registerWindowHost(sink)
        onDispose {
            FeedbackHostRegistry.unregisterWindowHost(sink)
            sink.release()
        }
    }
    AuroraFeedbackHost(
        sink = sink,
        modifier = modifier,
        useWindowBaseline = useWindowBaseline,
        shellActivity = null,
    )
}

/**
 * Shared feedback host. The snackbar is aligned to the host's bottom and lifted above the topmost
 * visible bottom chrome: window anchors (per-window, frame-synchronised), the shell chrome stack
 * (navigation/More row, mini player, search pill, IME, expanded player) or the window
 * navigation-bar/IME baseline. The constant gap is [FEEDBACK_GAP_DP].
 */
@Composable
internal fun AuroraFeedbackHost(
    sink: FeedbackSink,
    modifier: Modifier = Modifier,
    useWindowBaseline: Boolean = true,
    shellActivity: AbsSlidingMusicPanelActivity? = null,
) {
    val hostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(sink, hostState, resources) {
        sink.deliver { message ->
            val text = message.text.resolve(resources)?.toString() ?: return@deliver false
            val actionLabel = message.actionLabelRes?.let { resources.getString(it) }
            val result =
                hostState.showSnackbar(
                    message = text,
                    actionLabel = actionLabel,
                    withDismissAction = false,
                    duration = if (message.long) SnackbarDuration.Long else SnackbarDuration.Short,
                )
            result == SnackbarResult.ActionPerformed
        }
    }

    val density = LocalDensity.current
    val view = LocalView.current
    val rootView = view.rootView
    val navigationBarInsets = WindowInsets.navigationBars
    val imeInsets = WindowInsets.ime
    var hostBottomWindow by remember { mutableFloatStateOf(0f) }
    val shellMargin = rememberShellMargin(shellActivity)
    val navigationTarget =
        with(density) {
            (shellActivity?.navigationHeightWithInsets ?: 0).toDp()
        }
    val animatedNavigation =
        animateDpAsState(
            targetValue = navigationTarget,
            animationSpec = auroraNavigationTween(),
            label = "feedbackNavigation",
        )
    Box(
        modifier =
            modifier.onGloballyPositioned { coordinates ->
                hostBottomWindow = coordinates.boundsInWindow().bottom
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        AuroraSnackbarHost(
            hostState = hostState,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .graphicsLayer { alpha = if (hostBottomWindow > 0f) 1f else 0f }
                    .offset {
                        val gapPx = FEEDBACK_GAP_DP.dp.roundToPx()
                        var target = gapPx
                        if (useWindowBaseline) {
                            val navigationBar = navigationBarInsets.getBottom(this)
                            val ime = imeInsets.getBottom(this)
                            target = maxOf(target, maxOf(navigationBar, ime) + gapPx)
                        }
                        val anchorTop = FeedbackChromeAnchors.topEdgePx(rootView)
                        if (anchorTop != null && hostBottomWindow > 0f) {
                            target = maxOf(target, (hostBottomWindow - anchorTop).roundToInt() + gapPx)
                        }
                        val activity = shellActivity
                        if (activity != null && useWindowBaseline && hostBottomWindow > 0f) {
                            val windowBottomGap = (rootView.height - hostBottomWindow).coerceAtLeast(0f)
                            val shellTarget =
                                shellFeedbackTargetPx(
                                    activity = activity,
                                    animatedNavWithInsetsPx = animatedNavigation.value.roundToPx(),
                                    marginPx = shellMargin.margin,
                                    gapPx = gapPx,
                                )
                            target = maxOf(target, shellTarget - windowBottomGap.roundToInt())
                        }
                        IntOffset(0, -target)
                    },
        )
    }
}

@Composable
private fun rememberShellMargin(shellActivity: AbsSlidingMusicPanelActivity?): LibraryMargin {
    if (shellActivity == null) return LibraryMargin(0)
    val margin by shellActivity.floatingChromeMargin.observeAsState(LibraryMargin(0))
    return margin
}

/**
 * Snackbar bottom distance from the window bottom for the sliding shell chrome. The stack from
 * the bottom is system navigation bar / keyboard, navigation (or expanded More) row, bottom search
 * pill, mini player. The result already includes the 8 dp gap above the topmost visible element.
 */
private fun shellFeedbackTargetPx(
    activity: AbsSlidingMusicPanelActivity,
    animatedNavWithInsetsPx: Int,
    marginPx: Int,
    gapPx: Int,
): Int {
    val aurora = Preferences.isAuroraAppearance
    val ime = activity.imeChromeBottomInset
    val rawNavWithInsets = activity.navigationHeightWithInsets
    val navRow = activity.navigationHeight
    val bottomInset = (rawNavWithInsets - navRow).coerceAtLeast(0)
    val collapsed = activity.panelState == BottomSheetBehavior.STATE_COLLAPSED
    val navVisible = activity.isBottomNavVisible && !activity.isInOneTabMode
    val showNavRow = navVisible && (collapsed || aurora)
    val base =
        if (showNavRow) {
            maxOf(animatedNavWithInsetsPx, ime)
        } else {
            maxOf(bottomInset, ime)
        }
    if (!collapsed) {
        // Expanded player: the mini player, search pill and More row are hidden behind/above the
        // player; the navigation row stays visible in Aurora only. Player control anchors lift
        // the snackbar further.
        return base + gapPx
    }
    val accessory = activity.bottomSearchAccessoryHeight
    return when {
        marginPx > 0 -> {
            // Mini-player margin already carries the mini player plus the search accessory. While
            // the mini player slides in/out it can still be below the search pill, so keep the
            // pill clearance as the floor.
            base + maxOf(marginPx + gapPx, accessory)
        }

        accessory > 0 -> {
            // The 64 dp accessory is 8 dp gap + 48 dp pill + 8 dp gap above the pill top.
            base + accessory
        }

        else -> {
            base + gapPx
        }
    }
}

private fun FeedbackText.sameAs(other: FeedbackText): Boolean =
    when (this) {
        is FeedbackText.Plain -> {
            other is FeedbackText.Plain && text == other.text
        }

        is FeedbackText.Resource -> {
            other is FeedbackText.Resource &&
                resId == other.resId &&
                args.contentEquals(other.args)
        }
    }

private fun FeedbackText.resolve(resources: Resources): CharSequence? =
    when (this) {
        is FeedbackText.Plain -> {
            text
        }

        is FeedbackText.Resource -> {
            runCatching { resources.getString(resId, *args) }
                .getOrElse { resources.getString(resId) }
        }
    }

/**
 * Shared Aurora snackbar host. The same surface is used by the app-wide host and by the local
 * Compose scaffolds that still own their snackbar state.
 */
@Composable
fun AuroraSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState, modifier) { data ->
        AuroraSnackbar(data)
    }
}

@Composable
private fun AuroraSnackbar(data: SnackbarData) {
    val aurora = Preferences.isAuroraAppearance
    val container = if (aurora) AuroraDesign.glassStrong else MaterialTheme.colorScheme.inverseSurface
    val content = if (aurora) Color.White else MaterialTheme.colorScheme.inverseOnSurface
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        border = if (aurora) BorderStroke(1.dp, AuroraDesign.border) else null,
        shadowElevation = 6.dp,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = content,
                modifier = Modifier.weight(1f),
            )
            val actionLabel = data.visuals.actionLabel
            if (!actionLabel.isNullOrEmpty()) {
                TextButton(onClick = data::performAction) {
                    Text(text = actionLabel, color = content)
                }
            }
        }
    }
}
