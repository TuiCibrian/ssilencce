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

package com.ssilencce.ui.screen.profile

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ssilencce.R
import com.ssilencce.data.model.FavoriteLyricLine
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import kotlinx.coroutines.delay

private const val LYRIC_ROTATION_INTERVAL_MS = 8_000L

/**
 * Favorite lyric card of the profile. Up to five pinned lines rotate every eight seconds while
 * the screen is resumed; tapping the card advances manually. Reduced motion (system animator
 * scale 0) disables both the auto-rotation and the crossfade. The overflow sheet removes and
 * reorders lines.
 */
@Composable
fun ProfileFavoriteLyricCarousel(
    lines: List<FavoriteLyricLine>,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    if (lines.isEmpty()) return
    val context = LocalContext.current
    val reducedMotion =
        remember(context) {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var index by remember(lines) { mutableIntStateOf(0) }
    var showManage by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> resumed = true
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(lines.size) {
        if (lines.isEmpty()) index = 0 else index = index.coerceIn(0, lines.lastIndex)
    }

    LaunchedEffect(resumed, reducedMotion, lines.size, active, showManage) {
        if (!resumed || !active || showManage || reducedMotion || lines.size < 2) return@LaunchedEffect
        while (true) {
            delay(LYRIC_ROTATION_INTERVAL_MS)
            if (lines.isEmpty()) break
            index = (index + 1) % lines.size
        }
    }

    val current = lines[index.coerceIn(0, lines.lastIndex)]
    val manageLabel = stringResource(R.string.profile_favorite_lyrics_manage)
    val nextLabel = stringResource(R.string.profile_favorite_lyrics_next)
    ProfileGlassCard(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = nextLabel) {
                        if (lines.size > 1) index = (index + 1) % lines.size
                    },
        ) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.profile_favorite_lyric_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = profileMutedColor(),
                        modifier = Modifier.weight(1f),
                    )
                    AuroraIconButton(
                        onClick = { showManage = true },
                        contentDescription = manageLabel,
                        iconRes = R.drawable.ic_tune_24dp,
                        visualSize = 40.dp,
                        contentColor = profileMutedColor(),
                    )
                    AuroraIconButton(
                        onClick = { onRemove(current.line) },
                        contentDescription = stringResource(R.string.profile_favorite_lyric_clear),
                        iconRes = R.drawable.ic_close_24dp,
                        visualSize = 40.dp,
                        iconSize = 18.dp,
                        contentColor = profileMutedColor(),
                    )
                }
                if (reducedMotion) {
                    FavoriteLyricText(current)
                } else {
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        contentKey = { it.line },
                        label = "favoriteLyric",
                    ) { animatedLine ->
                        FavoriteLyricText(animatedLine)
                    }
                }
                if (lines.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        lines.indices.forEach { dot ->
                            Box(
                                modifier =
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (dot == index) {
                                                if (Preferences.isAuroraAppearance) AuroraDesign.foreground else MaterialTheme.colorScheme.onSurface
                                            } else {
                                                profileMutedColor().copy(alpha = .35f)
                                            },
                                        ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManage) {
        FavoriteLyricsDialog(
            lines = lines,
            onDismiss = { showManage = false },
            onRemove = onRemove,
            onMove = onMove,
        )
    }
}

@Composable
private fun FavoriteLyricText(line: FavoriteLyricLine) {
    Column {
        Text(
            text = "\u201C${line.line}\u201D",
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
            fontFamily = FontFamily.Serif,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp),
        )
        if (line.hasSource) {
            Text(
                text =
                    listOfNotNull(
                        line.title?.takeIf { it.isNotBlank() },
                        line.artist?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = profileMutedColor(),
                modifier = Modifier.padding(top = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FavoriteLyricsDialog(
    lines: List<FavoriteLyricLine>,
    onDismiss: () -> Unit,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    AuroraModal(
        title = stringResource(R.string.profile_favorite_lyrics_title),
        onDismissRequest = onDismiss,
        dismissLabel = stringResource(R.string.close_action),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            lines.forEachIndexed { index, line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(
                            text = line.line,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (line.hasSource) {
                            Text(
                                text =
                                    listOfNotNull(
                                        line.title?.takeIf { it.isNotBlank() },
                                        line.artist?.takeIf { it.isNotBlank() },
                                    ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = profileMutedColor(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    AuroraIconButton(
                        onClick = { onMove(index, index - 1) },
                        contentDescription = stringResource(R.string.profile_favorite_lyrics_move_up),
                        iconRes = R.drawable.ic_keyboard_arrow_up_24dp,
                        enabled = index > 0,
                        visualSize = 36.dp,
                    )
                    AuroraIconButton(
                        onClick = { onMove(index, index + 1) },
                        contentDescription = stringResource(R.string.profile_favorite_lyrics_move_down),
                        iconRes = R.drawable.ic_keyboard_arrow_down_24dp,
                        enabled = index < lines.lastIndex,
                        visualSize = 36.dp,
                    )
                    AuroraIconButton(
                        onClick = { onRemove(line.line) },
                        contentDescription = stringResource(R.string.profile_favorite_lyrics_remove),
                        iconRes = R.drawable.ic_delete_24dp,
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                    )
                }
            }
            Text(
                text = stringResource(R.string.profile_favorite_lyrics_max_hint, FavoriteLyricLine.MAX_LINES),
                style = MaterialTheme.typography.bodySmall,
                color = profileMutedColor(),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
