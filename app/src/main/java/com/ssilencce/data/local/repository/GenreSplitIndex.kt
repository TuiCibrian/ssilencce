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

package com.ssilencce.data.local.repository

import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.Song

/**
 * Immutable split-genre snapshot built from one library song scan.
 *
 * A multi-value tag combination is never a genre of its own: every split value gets a
 * deterministic synthetic id ([TagSplitPolicy.genreIdForName]) and a song belongs to each of its
 * genres (a song tagged "Pop; Singer & Songwriter" is listed under both "Pop" and
 * "Singer & Songwriter"). Untouched single-value genres use the same deterministic id scheme so
 * ids and navigation stay stable across processes.
 */
internal class GenreSplitSnapshot(
    val signature: String,
    val builtAtMillis: Long,
    val genresById: Map<Long, Genre>,
    /** First-occurrence order used by search results. */
    val genres: List<Genre>,
    val songsById: Map<Long, List<Song>>,
)

internal object GenreSplitIndexBuilder {
    fun build(
        songs: List<Song>,
        settings: TagSplitSettings,
        signature: String,
        builtAtMillis: Long,
    ): GenreSplitSnapshot {
        val groups = LinkedHashMap<String, MutableList<Song>>()
        val names = HashMap<String, String>()
        songs.forEach { song ->
            TagSplitResolver.genreNames(song, settings).forEach { name ->
                val key = TagSplitPolicy.key(name) ?: return@forEach
                names.putIfAbsent(key, TagSplitPolicy.normalizeName(name) ?: name)
                groups.getOrPut(key) { mutableListOf() }.add(song)
            }
        }

        val groupedById = LinkedHashMap<Long, MutableList<Song>>()
        val displayNameById = HashMap<Long, String>()
        val collidedIds = HashSet<Long>()
        groups.forEach { (key, group) ->
            val name = names.getValue(key)
            val id = TagSplitPolicy.genreIdForName(name)
            displayNameById.putIfAbsent(id, name)
            val existing = groupedById[id]
            if (existing == null) {
                groupedById[id] = group.toMutableList()
            } else {
                // A 32-bit hash collision between two distinct names shares one deterministic id;
                // merge their songs so neither genre loses entries.
                collidedIds += id
                existing.addAll(group)
            }
        }

        val genresById = HashMap<Long, Genre>(groupedById.size)
        val songsById = HashMap<Long, List<Song>>(groupedById.size)
        val orderedGenres = ArrayList<Genre>(groupedById.size)
        groupedById.forEach { (id, rawSongs) ->
            val name = displayNameById.getValue(id)
            TagSplitPolicy.rememberSplitGenre(id, name)
            val uniqueSongs = if (id in collidedIds) rawSongs.distinctBy { it.id } else rawSongs
            val sortedSongs = with(SongSortMode.GenreSongs) { uniqueSongs.sorted() }
            val genre = Genre(id, name, sortedSongs.size)
            orderedGenres += genre
            genresById[id] = genre
            songsById[id] = sortedSongs
        }
        return GenreSplitSnapshot(
            signature = signature,
            builtAtMillis = builtAtMillis,
            genresById = genresById,
            genres = orderedGenres,
            songsById = songsById,
        )
    }
}
