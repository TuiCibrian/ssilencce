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

import kotlinx.serialization.Serializable

/**
 * Descriptor of the library list a named queue was created from.
 *
 * The [key] identifies the source across restarts and player sessions: two plays of the same
 * album/folder/search resolve to the same queue, while different sources never share one.
 * [displayName] is only used when the queue is created (and is already localized by the caller).
 */
@Serializable
data class QueueSource(
    val type: Type,
    val displayName: String,
    val entityId: Long? = null,
    val identifier: String? = null,
) {
    enum class Type {
        AllSongs,
        Album,
        Artist,
        AlbumArtist,
        Composer,
        Genre,
        Year,
        Folder,
        Playlist,
        Favorites,
        Search,
        SmartList,
    }

    val key: String
        get() =
            buildString {
                append(type.name)
                val suffix = entityId?.toString() ?: identifier?.takeIf { it.isNotBlank() }
                if (suffix != null) {
                    append(':')
                    append(suffix)
                }
            }

    companion object {
        fun allSongs(displayName: String): QueueSource = QueueSource(Type.AllSongs, displayName)

        fun album(
            id: Long,
            displayName: String,
        ): QueueSource = QueueSource(Type.Album, displayName, entityId = id)

        fun artist(
            id: Long,
            displayName: String,
        ): QueueSource = QueueSource(Type.Artist, displayName, entityId = id)

        fun albumArtist(
            name: String,
            displayName: String,
        ): QueueSource = QueueSource(Type.AlbumArtist, displayName, identifier = name)

        fun composer(
            name: String,
            displayName: String,
        ): QueueSource = QueueSource(Type.Composer, displayName, identifier = name)

        fun genre(
            id: Long,
            displayName: String,
        ): QueueSource = QueueSource(Type.Genre, displayName, entityId = id)

        fun year(
            year: Int,
            displayName: String,
        ): QueueSource = QueueSource(Type.Year, displayName, entityId = year.toLong())

        fun folder(
            path: String,
            displayName: String,
        ): QueueSource = QueueSource(Type.Folder, displayName, identifier = path)

        fun playlist(
            id: Long,
            displayName: String,
        ): QueueSource = QueueSource(Type.Playlist, displayName, entityId = id)

        fun favorites(displayName: String): QueueSource = QueueSource(Type.Favorites, displayName)

        fun search(
            query: String,
            displayName: String,
        ): QueueSource = QueueSource(Type.Search, displayName, identifier = query)

        fun smartList(
            id: String,
            displayName: String,
        ): QueueSource = QueueSource(Type.SmartList, displayName, identifier = id)
    }
}
