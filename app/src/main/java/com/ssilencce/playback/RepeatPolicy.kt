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

package com.ssilencce.playback

import androidx.media3.common.Player

/**
 * Two independent repeat choices, mirroring the Musicolet model:
 * - [SongEnd] decides what happens when a song reaches its end.
 * - [QueueEnd] decides what happens when the last song of the queue is over.
 *
 * Media3 only exposes one repeat mode, so [media3RepeatMode] collapses the pair into the closest
 * engine state and the service handles the remaining transitions (pause at song end, jump to the
 * next saved queue and re-shuffle) on automatic item transitions and `STATE_ENDED`.
 */
object RepeatPolicy {
    enum class SongEnd(
        val storageValue: String,
    ) {
        PlayNext("play_next_song"),
        StopAfterSong("stop_after_this_song"),
        RepeatSong("repeat_song"),
        LoadNextAndPause("load_next_and_pause"),
        ;

        companion object {
            fun fromStorage(value: String?): SongEnd =
                entries.firstOrNull { it.storageValue == value } ?: PlayNext

            /** Quick cycle used by long-press and the legacy repeat buttons. */
            fun next(current: SongEnd): SongEnd = entries[(current.ordinal + 1) % entries.size]
        }
    }

    enum class QueueEnd(
        val storageValue: String,
    ) {
        NextQueue("jump_to_next_queue"),
        Stop("just_stop_there"),
        RepeatQueue("repeat_queue"),
        ;

        companion object {
            fun fromStorage(value: String?): QueueEnd =
                entries.firstOrNull { it.storageValue == value } ?: NextQueue
        }
    }

    data class State(
        val songEnd: SongEnd = SongEnd.PlayNext,
        val queueEnd: QueueEnd = QueueEnd.NextQueue,
        val jumpToFirstQueue: Boolean = true,
        val resumeNextQueue: Boolean = true,
        val reshuffleOnRepeat: Boolean = false,
    )

    fun media3RepeatMode(state: State): Int =
        when {
            state.songEnd == SongEnd.RepeatSong -> Player.REPEAT_MODE_ONE
            state.queueEnd == QueueEnd.RepeatQueue -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }

    /**
     * "Stop after this song" is a one-shot pause handled by the engine; "load next and pause" is
     * handled after the automatic transition so the next item starts paused at its beginning.
     */
    fun pausesAtEndOfSong(state: State): Boolean = state.songEnd == SongEnd.StopAfterSong

    /**
     * Only automatic item transitions are candidates: a user-requested seek must keep playing
     * normally, and a playlist change is not a finished song.
     */
    fun shouldPauseLoadedItem(
        state: State,
        transitionReason: Int,
    ): Boolean =
        state.songEnd == SongEnd.LoadNextAndPause &&
            transitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO

    /**
     * Maps the previous single repeat cycle to the pair. `Off` used to mean "stop at the end of the
     * queue", so it becomes Play next song + Just stop there; the new jump default is only used
     * for installs without a stored legacy mode.
     */
    fun fromLegacy(
        media3RepeatMode: Int,
        loadNextAndPauseActive: Boolean,
    ): State =
        when {
            loadNextAndPauseActive -> State(SongEnd.LoadNextAndPause, QueueEnd.RepeatQueue)
            media3RepeatMode == Player.REPEAT_MODE_ONE -> State(SongEnd.RepeatSong, QueueEnd.Stop)
            media3RepeatMode == Player.REPEAT_MODE_ALL -> State(SongEnd.PlayNext, QueueEnd.RepeatQueue)
            else -> State(SongEnd.PlayNext, QueueEnd.Stop)
        }

    /**
     * An external controller (notification custom action, Android Auto, a Cast sender) can still
     * request one of the three Media3 modes. Fold that request back into the pair so the two models
     * never disagree.
     */
    fun fromExternalMedia3Mode(
        state: State,
        media3RepeatMode: Int,
    ): State =
        when (media3RepeatMode) {
            Player.REPEAT_MODE_ONE -> state.copy(songEnd = SongEnd.RepeatSong)
            Player.REPEAT_MODE_ALL -> state.copy(songEnd = SongEnd.PlayNext, queueEnd = QueueEnd.RepeatQueue)
            else -> state.copy(songEnd = SongEnd.PlayNext, queueEnd = QueueEnd.Stop)
        }

    fun isRepeatActive(state: State): Boolean =
        state.songEnd != SongEnd.PlayNext || state.queueEnd == QueueEnd.RepeatQueue
}
