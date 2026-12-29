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

package com.ssilencce.data.model

/**
 * One resolvable row of a saved queue while browsing it without switching playback.
 * [queueIndex] is the item position inside the saved queue, so a later switch can start exactly
 * at that row even when some preceding media ids no longer resolve.
 */
data class NamedQueueBrowserEntry(
    val song: Song,
    val queueIndex: Int,
)

/**
 * A saved queue resolved for the in-place shown-queue view: its playable rows and the stored
 * resume row that playback would start at when the queue is resumed.
 */
data class NamedQueueBrowser(
    val entries: List<NamedQueueBrowserEntry>,
    val resumeIndex: Int,
    val shuffleEnabled: Boolean = false,
)
