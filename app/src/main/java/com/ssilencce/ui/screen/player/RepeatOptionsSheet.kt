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

package com.ssilencce.ui.screen.player

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.playback.RepeatBasicPreset
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.playback.basicPreset
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSwitchRow

@StringRes
fun RepeatPolicy.SongEnd.repeatLabelRes(): Int =
    when (this) {
        RepeatPolicy.SongEnd.PlayNext -> R.string.repeat_play_next_song
        RepeatPolicy.SongEnd.StopAfterSong -> R.string.repeat_stop_after_this_song
        RepeatPolicy.SongEnd.RepeatSong -> R.string.repeat_same_song
        RepeatPolicy.SongEnd.LoadNextAndPause -> R.string.repeat_mode_load_next_pause
    }

@StringRes
fun RepeatPolicy.QueueEnd.repeatLabelRes(): Int =
    when (this) {
        RepeatPolicy.QueueEnd.NextQueue -> R.string.repeat_jump_to_next_queue
        RepeatPolicy.QueueEnd.Stop -> R.string.repeat_just_stop_there
        RepeatPolicy.QueueEnd.RepeatQueue -> R.string.repeat_same_queue
    }

/** Song-end state icon: a "1" glyph in a loop, an arrow, a stop glyph or the pause variant. */
@DrawableRes
fun RepeatPolicy.SongEnd.repeatIconRes(): Int =
    when (this) {
        RepeatPolicy.SongEnd.PlayNext -> R.drawable.ic_song_next_24dp
        RepeatPolicy.SongEnd.StopAfterSong -> R.drawable.ic_song_stop_24dp
        RepeatPolicy.SongEnd.RepeatSong -> R.drawable.ic_song_repeat_24dp
        RepeatPolicy.SongEnd.LoadNextAndPause -> R.drawable.ic_song_load_next_pause_24dp
    }

/** Queue-end state icon: a "Q" glyph in a loop, an arrow or a stop glyph. */
@DrawableRes
fun RepeatPolicy.QueueEnd.repeatIconRes(): Int =
    when (this) {
        RepeatPolicy.QueueEnd.NextQueue -> R.drawable.ic_queue_next_24dp
        RepeatPolicy.QueueEnd.Stop -> R.drawable.ic_queue_stop_24dp
        RepeatPolicy.QueueEnd.RepeatQueue -> R.drawable.ic_queue_repeat_24dp
    }

@DrawableRes
fun RepeatBasicPreset.repeatIconRes(): Int =
    when (this) {
        RepeatBasicPreset.RepeatSong -> R.drawable.ic_song_repeat_24dp
        RepeatBasicPreset.RepeatQueue -> R.drawable.ic_queue_repeat_24dp
        RepeatBasicPreset.Off -> R.drawable.ic_song_next_24dp
    }

@StringRes
fun RepeatBasicPreset.repeatLabelRes(): Int =
    when (this) {
        RepeatBasicPreset.RepeatSong -> R.string.repeat_basic_song_title
        RepeatBasicPreset.RepeatQueue -> R.string.repeat_basic_queue_title
        RepeatBasicPreset.Off -> R.string.repeat_basic_off_title
    }

@StringRes
fun RepeatBasicPreset.repeatSummaryRes(): Int =
    when (this) {
        RepeatBasicPreset.RepeatSong -> R.string.repeat_basic_song_summary
        RepeatBasicPreset.RepeatQueue -> R.string.repeat_basic_queue_summary
        RepeatBasicPreset.Off -> R.string.repeat_basic_off_summary
    }

/**
 * Compact icon for the player button: the Basic preset icon when the pair matches a preset,
 * otherwise the song-end icon (the queue axis has its own button in Advanced mode).
 */
@DrawableRes
fun RepeatPolicy.State.repeatIconRes(): Int =
    when (basicPreset()) {
        RepeatBasicPreset.RepeatSong -> RepeatBasicPreset.RepeatSong.repeatIconRes()
        RepeatBasicPreset.RepeatQueue -> RepeatBasicPreset.RepeatQueue.repeatIconRes()
        RepeatBasicPreset.Off -> RepeatBasicPreset.Off.repeatIconRes()
        null -> songEnd.repeatIconRes()
    }

@Composable
fun RepeatModeIcon(
    state: RepeatPolicy.State,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(state.repeatIconRes()),
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        tint = tint,
    )
}

/** Board order: Stop after this song, Play next song, Repeat this song, Load next and pause. */
private val RepeatSongEndOrder =
    listOf(
        RepeatPolicy.SongEnd.StopAfterSong,
        RepeatPolicy.SongEnd.PlayNext,
        RepeatPolicy.SongEnd.RepeatSong,
        RepeatPolicy.SongEnd.LoadNextAndPause,
    )

/** Board order: Stop, Jump to next queue, Repeat queue. */
private val RepeatQueueEndOrder =
    listOf(
        RepeatPolicy.QueueEnd.Stop,
        RepeatPolicy.QueueEnd.NextQueue,
        RepeatPolicy.QueueEnd.RepeatQueue,
    )

/**
 * Repeat options modal used by Compose screens (Now Playing, queue). Centred Aurora modal with
 * the Basic/Advanced tabs and the shared choice/switch rows.
 */
@Composable
fun RepeatOptionsModal(
    state: RepeatPolicy.State,
    tab: RepeatUiTab,
    onTabChange: (RepeatUiTab) -> Unit,
    onPresetChange: (RepeatPolicy.SongEnd, RepeatPolicy.QueueEnd) -> Unit,
    onSongEndChange: (RepeatPolicy.SongEnd) -> Unit,
    onQueueEndChange: (RepeatPolicy.QueueEnd) -> Unit,
    onJumpToFirstQueueChange: (Boolean) -> Unit,
    onResumeNextQueueChange: (Boolean) -> Unit,
    onReshuffleOnRepeatChange: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AuroraModal(
        title = stringResource(R.string.repeat_options_title),
        onDismissRequest = onDismissRequest,
        dismissLabel = stringResource(R.string.action_done),
        onDismiss = onDismissRequest,
    ) {
        RepeatOptionsBody(
            state = state,
            tab = tab,
            onTabChange = onTabChange,
            onPresetChange = onPresetChange,
            onSongEndChange = onSongEndChange,
            onQueueEndChange = onQueueEndChange,
            onJumpToFirstQueueChange = onJumpToFirstQueueChange,
            onResumeNextQueueChange = onResumeNextQueueChange,
            onReshuffleOnRepeatChange = onReshuffleOnRepeatChange,
        )
    }
}

/**
 * Content host used by the app-rendered notification route. The notification cannot start an
 * activity through the playback service on Android 12+ (notification trampolines are blocked), so
 * the action opens MainActivity directly and the activity shows this dialog fragment.
 */
@Composable
fun RepeatOptionsModalContent(
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit,
) {
    val state by playerViewModel.repeatSettingsFlow.collectAsStateWithLifecycle()
    val tab by playerViewModel.repeatUiTabFlow.collectAsStateWithLifecycle()
    AuroraModalContent(
        title = stringResource(R.string.repeat_options_title),
        onDismissRequest = onDismiss,
        dismissLabel = stringResource(R.string.action_done),
        onDismiss = onDismiss,
    ) {
        RepeatOptionsBody(
            state = state,
            tab = tab,
            onTabChange = playerViewModel::setRepeatUiTab,
            onPresetChange = playerViewModel::setRepeatPreset,
            onSongEndChange = playerViewModel::setRepeatSongEnd,
            onQueueEndChange = playerViewModel::setRepeatQueueEnd,
            onJumpToFirstQueueChange = playerViewModel::setRepeatJumpToFirstQueue,
            onResumeNextQueueChange = playerViewModel::setRepeatResumeNextQueue,
            onReshuffleOnRepeatChange = playerViewModel::setRepeatReshuffleOnRepeat,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepeatOptionsBody(
    state: RepeatPolicy.State,
    tab: RepeatUiTab,
    onTabChange: (RepeatUiTab) -> Unit,
    onPresetChange: (RepeatPolicy.SongEnd, RepeatPolicy.QueueEnd) -> Unit,
    onSongEndChange: (RepeatPolicy.SongEnd) -> Unit,
    onQueueEndChange: (RepeatPolicy.QueueEnd) -> Unit,
    onJumpToFirstQueueChange: (Boolean) -> Unit,
    onResumeNextQueueChange: (Boolean) -> Unit,
    onReshuffleOnRepeatChange: (Boolean) -> Unit,
) {
    val selectedPreset = state.basicPreset()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 4.dp),
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            RepeatUiTab.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = tab == entry,
                    onClick = { onTabChange(entry) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = RepeatUiTab.entries.size),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (entry == RepeatUiTab.Basic) {
                                    R.string.repeat_basic_section_title
                                } else {
                                    R.string.repeat_advanced_section_title
                                },
                            ),
                    )
                }
            }
        }
        if (tab == RepeatUiTab.Basic) {
            RepeatBasicPreset.entries.forEach { preset ->
                AuroraChoiceRow(
                    label = stringResource(preset.repeatLabelRes()),
                    summary = stringResource(preset.repeatSummaryRes()),
                    selected = preset == selectedPreset,
                    iconRes = preset.repeatIconRes(),
                    onClick = {
                        onTabChange(RepeatUiTab.Basic)
                        when (preset) {
                            RepeatBasicPreset.RepeatSong -> {
                                onSongEndChange(RepeatPolicy.SongEnd.RepeatSong)
                            }

                            RepeatBasicPreset.RepeatQueue -> {
                                onPresetChange(RepeatPolicy.SongEnd.PlayNext, RepeatPolicy.QueueEnd.RepeatQueue)
                            }

                            RepeatBasicPreset.Off -> {
                                onPresetChange(RepeatPolicy.SongEnd.PlayNext, RepeatPolicy.QueueEnd.Stop)
                            }
                        }
                    },
                )
            }
        } else {
            AuroraSectionHeader(stringResource(R.string.repeat_song_end_title))
            RepeatSongEndOrder.forEach { mode ->
                AuroraChoiceRow(
                    label = stringResource(mode.repeatLabelRes()),
                    selected = state.songEnd == mode,
                    iconRes = mode.repeatIconRes(),
                    onClick = {
                        onTabChange(RepeatUiTab.Advanced)
                        onSongEndChange(mode)
                    },
                )
            }
            AuroraSectionHeader(stringResource(R.string.repeat_queue_end_title))
            RepeatQueueEndOrder.forEach { mode ->
                AuroraChoiceRow(
                    label = stringResource(mode.repeatLabelRes()),
                    selected = state.queueEnd == mode,
                    iconRes = mode.repeatIconRes(),
                    onClick = {
                        onTabChange(RepeatUiTab.Advanced)
                        onQueueEndChange(mode)
                    },
                )
            }
            AuroraSectionHeader(stringResource(R.string.repeat_advanced_section_title))
            AuroraSwitchRow(
                title = stringResource(R.string.repeat_jump_to_first_queue_title),
                summary = stringResource(R.string.repeat_jump_to_first_queue_summary),
                checked = state.jumpToFirstQueue,
                onCheckedChange = {
                    onTabChange(RepeatUiTab.Advanced)
                    onJumpToFirstQueueChange(it)
                },
            )
            AuroraSwitchRow(
                title = stringResource(R.string.repeat_resume_next_queue_title),
                summary = stringResource(R.string.repeat_resume_next_queue_summary),
                checked = state.resumeNextQueue,
                onCheckedChange = {
                    onTabChange(RepeatUiTab.Advanced)
                    onResumeNextQueueChange(it)
                },
            )
            AuroraSwitchRow(
                title = stringResource(R.string.repeat_reshuffle_on_repeat_title),
                summary = stringResource(R.string.repeat_reshuffle_on_repeat_summary),
                checked = state.reshuffleOnRepeat,
                onCheckedChange = {
                    onTabChange(RepeatUiTab.Advanced)
                    onReshuffleOnRepeatChange(it)
                },
            )
        }
    }
}
