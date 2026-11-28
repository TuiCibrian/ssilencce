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

package com.ssilencce.playback.notification

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.ssilencce.data.model.Song
import com.ssilencce.util.GhostMode
import com.ssilencce.util.TagWebsiteFilter

/** One row of the Classic notification's Up next list. */
internal data class UpNextEntry(
    val queueIndex: Int,
    val mediaId: String,
    val title: String,
    val artist: String?,
    val isGhost: Boolean,
)

/**
 * Resolves the next queue items shown by the expanded Classic notification.
 *
 * Window indices are playlist indices, not playback positions: ExoPlayer keeps the playlist in
 * queue order and resolves shuffle/repeat through Timeline.getNextWindowIndex with the installed
 * ShuffleOrder (the same call behind Player.getNextMediaItemIndex). Walking the timeline keeps
 * the preview aligned with the real next/previous and crossfade preload. Repeat-all wraps around
 * the queue. Repeat-one and repeat-off do not wrap because manual skips ignore repeat-one
 * (`getRepeatModeForNavigation`); this is a queue preview, not the auto-advance target. Ghost
 * songs stay in the list as masked entries so tapping them is still possible without revealing
 * their metadata.
 */
internal object ClassicUpNext {
    private const val MAX_ITEMS = 3

    fun entries(player: Player): List<UpNextEntry> {
        val timeline = player.currentTimeline
        val currentIndex = player.currentMediaItemIndex
        if (timeline.isEmpty || currentIndex !in 0 until timeline.windowCount) return emptyList()
        // Same navigation policy as BasePlayer.getRepeatModeForNavigation(): manual skips move to
        // the following item even in repeat-one, and only repeat-all wraps at the end.
        val navigationRepeatMode =
            if (player.repeatMode == Player.REPEAT_MODE_ALL) {
                Player.REPEAT_MODE_ALL
            } else {
                Player.REPEAT_MODE_OFF
            }
        val shuffleEnabled = player.shuffleModeEnabled
        val entries = mutableListOf<UpNextEntry>()
        var index = currentIndex
        while (entries.size < MAX_ITEMS) {
            val nextIndex =
                timeline.getNextWindowIndex(index, navigationRepeatMode, shuffleEnabled)
            if (nextIndex == C.INDEX_UNSET || nextIndex == currentIndex || nextIndex == index) break
            index = nextIndex
            val mediaItem = player.getMediaItemAt(index)
            val metadata = mediaItem.mediaMetadata
            val rawTitle =
                metadata.title
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: metadata.displayTitle?.toString().orEmpty()
            if (rawTitle.isBlank()) continue
            val title =
                TagWebsiteFilter
                    .forEverywhere(rawTitle)
                    ?.takeIf { it.isNotBlank() }
                    ?: rawTitle
            val artist =
                metadata.artist
                    ?.toString()
                    ?.let { TagWebsiteFilter.forEverywhere(it) }
                    ?.takeIf { it.isNotBlank() }
            entries +=
                UpNextEntry(
                    queueIndex = index,
                    mediaId = mediaItem.mediaId,
                    title = title,
                    artist = artist,
                    isGhost = mediaItem.isGhostItem(),
                )
        }
        return entries
    }

    private fun MediaItem.isGhostItem(): Boolean {
        val configuration = localConfiguration ?: return false
        val song = configuration.tag as? Song
        return if (song != null) {
            GhostMode.isGhostSong(song)
        } else {
            GhostMode.isGhostPath(configuration.uri.path)
        }
    }
}
