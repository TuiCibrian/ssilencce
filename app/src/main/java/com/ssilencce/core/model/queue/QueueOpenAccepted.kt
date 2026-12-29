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

package com.ssilencce.core.model.queue

/**
 * Identity of a source request that was actually accepted by `PlayerViewModel.openQueue`.
 *
 * A completed request coroutine is not success: the request may have been superseded, refused
 * (queue limit/activation failure) or cancelled before/while it ran. Callers that must change
 * playback-wide state after a source start (for example the library play-all order) use this
 * identity to verify that the accepted queue is still the active one.
 */
data class QueueOpenAccepted(
    val queueId: String,
    val sourceKey: String?,
)
