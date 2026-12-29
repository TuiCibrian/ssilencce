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

package com.ssilencce.ui.component.compose

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.ui.component.base.FloatingChromePadding
import com.ssilencce.ui.component.base.findSlidingMusicPanelActivity
import com.ssilencce.ui.theme.auroraNavigationTween

/**
 * Bottom content padding for a scrollable Compose surface hosted by the sliding shell.
 *
 * Reads the same synchronous navigation height and animated mini-player margin as the View
 * helper, so lists, grids and detail screens share one spacing rule (nav bar + mini player +
 * bottom search field when visible + 16 dp).
 */
@Composable
fun floatingChromeBottomPadding(): Dp {
    val context = LocalContext.current
    val activity = remember(context) { context.findSlidingMusicPanelActivity() }
    if (activity == null) {
        return WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            FloatingChromePadding.EXTRA_SPACE_DP.dp
    }
    val margin by activity.floatingChromeMargin.observeAsState(LibraryMargin(0))
    val navigationHeightWithInsets = activity.navigationHeightWithInsets
    val searchAccessoryHeight = activity.bottomSearchAccessoryHeight
    val density = LocalDensity.current
    return with(density) {
        FloatingChromePadding
            .contentBottomPadding(
                resources = activity.resources,
                navigationHeightWithInsets = navigationHeightWithInsets,
                margin = margin,
                searchAccessoryHeight = searchAccessoryHeight,
            ).toDp()
    }
}

/**
 * Bottom padding for long content inside a modal or sheet whose window is not docked to the
 * shell chrome: navigation-bar inset plus the shared 16 dp tap margin.
 */
@Composable
fun modalBottomPadding(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        FloatingChromePadding.EXTRA_SPACE_DP.dp

/**
 * Lifts a pinned bottom search pill above the shared floating chrome: the navigation/More row,
 * or the keyboard while it animates.
 *
 * The keyboard height is read inside the layout phase from the shell's frame-synchronised
 * [com.ssilencce.ui.component.base.AbsSlidingMusicPanelActivity.imeChromeBottomInset], so the pill
 * travels with the keyboard on open and close, does not recompose the screen on every frame and
 * never runs a second tween after the keyboard settles. A navigation/More row change keeps the
 * shared 260 ms shell motion.
 */
@Composable
fun Modifier.searchPillChromeOffset(gap: Dp = 8.dp): Modifier {
    val context = LocalContext.current
    val activity = remember(context) { context.findSlidingMusicPanelActivity() }
    val density = LocalDensity.current
    val navigationTarget = with(density) { (activity?.navigationHeightWithInsets ?: 0).toDp() }
    val animatedNavigation =
        animateDpAsState(
            targetValue = navigationTarget,
            animationSpec = auroraNavigationTween(),
            label = "searchPillNavigation",
        )
    val gapPx = with(density) { gap.roundToPx() }
    return offset {
        val navigation = animatedNavigation.value.roundToPx()
        val ime = activity?.imeChromeBottomInset ?: 0
        IntOffset(0, -(maxOf(navigation, ime) + gapPx))
    }
}

/**
 * Lifts a bottom-pinned Compose element (the queue Locate pill) to [gap] above the topmost
 * floating chrome element: the collapsed mini player when it is shown, otherwise the pinned
 * bottom search field. Both the search field and the mini player keep the same [gap] from the
 * next chrome element below them, so the locate pill sits on the same visual rhythm whether or not
 * a mini player is visible.
 *
 * The navigation/More row uses the shared 260 ms shell motion, while the keyboard height is read
 * in the layout phase from the shell's frame-synchronised IME value (the same source as
 * [searchPillChromeOffset]), so the pill rises and falls in the same frame as the search pill and
 * mini player when the keyboard opens or closes without recomposing the screen per frame.
 */
@Composable
fun Modifier.floatingChromeStackOffset(gap: Dp = 8.dp): Modifier {
    val context = LocalContext.current
    val activity = remember(context) { context.findSlidingMusicPanelActivity() }
    val density = LocalDensity.current
    if (activity == null) {
        val gapPx = with(density) { gap.roundToPx() }
        return offset { IntOffset(0, -gapPx) }
    }
    val navigationTarget = with(density) { activity.navigationHeightWithInsets.toDp() }
    val animatedNavigation =
        animateDpAsState(
            targetValue = navigationTarget,
            animationSpec = auroraNavigationTween(),
            label = "floatingChromeStackNavigation",
        )
    val margin by activity.floatingChromeMargin.observeAsState(LibraryMargin(0))
    val accessoryHeight = activity.bottomSearchAccessoryHeight
    val gapPx = with(density) { gap.roundToPx() }
    // The mini-player margin already contains the mini player plus the search accessory; without
    // the mini player the accessory height includes one more top gap before the search pill top.
    val stackHeightPx =
        if (margin.margin > 0) {
            margin.margin
        } else {
            (accessoryHeight - gapPx).coerceAtLeast(0)
        }
    return offset {
        val navigation = animatedNavigation.value.roundToPx()
        val ime = activity.imeChromeBottomInset
        IntOffset(0, -(maxOf(navigation, ime) + stackHeightPx + gapPx))
    }
}
