/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.download

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Hand-off of a link shared into the app (Spotify/Deezer share intent).
 * [MainActivity] offers the link; the Downloads destination consumes it.
 *
 * SPEC-4: [offer] also emits on [links], so a link shared while the user is
 * already on the Downloads page (no navigation, no fragment recreation) is
 * still handled. [pendingLink]/[consume] cover links offered before the
 * destination exists; [consumeOffer] prevents a flow-delivered link from
 * being handled a second time from the pending slot (and vice versa).
 */
object DownloadShareLinks {
    private val _links =
        MutableSharedFlow<String>(
            replay = 0,
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val links: SharedFlow<String> = _links.asSharedFlow()

    @Volatile
    private var pendingLink: String? = null

    fun offer(link: String) {
        pendingLink = link
        _links.tryEmit(link)
    }

    fun consume(): String? {
        val link = pendingLink
        pendingLink = null
        return link
    }

    /**
     * Returns true (and clears the pending slot) when [link] is still the
     * pending offer. The fragment's flow collector uses this to handle each
     * offer exactly once even if the same link is also consumed from the
     * pending slot by `onCreate`/`onResume`.
     */
    fun consumeOffer(link: String): Boolean {
        if (pendingLink == link) {
            pendingLink = null
            return true
        }
        return false
    }
}
