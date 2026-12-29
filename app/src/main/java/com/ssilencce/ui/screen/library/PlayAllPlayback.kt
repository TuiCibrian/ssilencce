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

package com.ssilencce.ui.screen.library

import androidx.lifecycle.viewModelScope
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.model.shuffle.OpenShuffleMode
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.data.model.Song
import com.ssilencce.ui.screen.player.PlayerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Starts a library source through the unified queue path in the header's saved order.
 *
 * `openQueue` owns the reuse/preserve rule, so a playing song that belongs to the target queue is
 * not interrupted. A completed request is not success: the typed shuffle state is applied only
 * when the request reports that it actually accepted this source queue and that queue is still
 * active, so a refused, stale or cancelled request never randomizes the previous queue. Shuffle
 * explicitly selects standard Shuffle instead of retaining an already-active Randomize order.
 *
 * A special mode first orders the source songs for that source only. The resulting queue opens
 * with shuffle off so the criterion order is what plays; the active queue is never reordered.
 */
fun PlayerViewModel.playAllFromHeader(
    songs: List<Song>,
    source: QueueSource?,
    mode: PlayAllMode,
) {
    if (songs.isEmpty()) return
    val specialMode = mode.specialMode
    if (specialMode != null) {
        viewModelScope.launch {
            // A failed smart order must not drop the source or crash the player scope; fall
            // back to the source's current order instead.
            val orderedSongs =
                try {
                    orderSongsForPlayAll(songs, specialMode)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    songs
                }
            if (orderedSongs.isEmpty()) return@launch
            openQueue(
                queue = orderedSongs,
                shuffleMode = OpenShuffleMode.Off,
                source = source,
                onQueueAccepted = { accepted ->
                    val sameSource = source == null || accepted.sourceKey == source.key
                    if (sameSource && activeNamedQueueIdFlow.value == accepted.queueId) {
                        setShuffleModeState(ShuffleModeState.Off)
                    }
                },
            )
        }
        return
    }
    val targetShuffleState =
        when (mode) {
            PlayAllMode.Off -> ShuffleModeState.Off
            PlayAllMode.Shuffle -> ShuffleModeState.Shuffle
            PlayAllMode.Randomize -> ShuffleModeState.Randomize
            is PlayAllMode.Special -> ShuffleModeState.Off
        }
    openQueue(
        queue = songs,
        shuffleMode = if (mode == PlayAllMode.Off) OpenShuffleMode.Off else OpenShuffleMode.On,
        source = source,
        onQueueAccepted = { accepted ->
            val sameSource = source == null || accepted.sourceKey == source.key
            if (sameSource && activeNamedQueueIdFlow.value == accepted.queueId) {
                setShuffleModeState(targetShuffleState)
            }
        },
    )
}
