/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.profile

import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.data.local.repository.TagSplitResolver
import com.ssilencce.data.local.room.ArtistFirstPlay
import com.ssilencce.data.local.room.ArtistFirstPlayBySong
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.util.GhostMode
import com.ssilencce.util.Preferences
import java.util.Locale

/** One recorded play-count row of a song before resolving its artists. */
data class ProfileArtistPlay(
    val songId: Long,
    val recordedArtistName: String,
    val playCount: Long,
)

/** One resolved profile artist with its full play count and current-library artist model. */
data class ProfileArtistAggregate(
    val name: String,
    val artist: Artist?,
    val playCount: Long,
    val inLibrary: Boolean,
)

/**
 * Resolves profile artist credits from the current library songs instead of the artist snapshots
 * stored in Room when each song was first played or when play events were recorded.
 *
 * Current songs always go through [TagSplitResolver] with the configured [TagSplitSettings], so
 * the user's `/` or `\` band names are never split unless configured. Stored legacy artist strings
 * are used only as a fallback for songs no longer in the library; those strings are additionally
 * split on the documented legacy joiners (`/` and `\`) without ever changing a tag.
 */
class ProfileArtistResolver(
    librarySongs: Collection<Song>,
    private val settings: TagSplitSettings,
    private val useAlbumArtistFallback: Boolean,
) {
    private val songsById = HashMap<Long, Song>(librarySongs.size)
    private val songsByArtistKey = HashMap<String, MutableList<Song>>()
    private val displayNamesByKey = HashMap<String, String>()
    private val artistsByKey = HashMap<String, Artist>()

    private val legacySeparators: List<String> =
        buildList {
            val configured = settings.separators.filter { it.isNotEmpty() }
            addAll(configured)
            LEGACY_ARTIST_SEPARATORS.forEach { legacy ->
                if (configured.none { it.equals(legacy, ignoreCase = true) }) add(legacy)
            }
        }

    init {
        librarySongs.forEach { song ->
            songsById[song.id] = song
            currentArtistNames(song).forEach { name ->
                val key = TagSplitPolicy.key(name) ?: return@forEach
                displayNamesByKey.putIfAbsent(key, name)
                songsByArtistKey.getOrPut(key) { mutableListOf() }.add(song)
            }
        }
    }

    /** Current-library artists of [song], split through [TagSplitResolver] when enabled. */
    fun currentArtistNames(song: Song): List<String> {
        if (!settings.isEnabled(TagSplitField.Artist)) {
            val resolved =
                TagSplitPolicy.normalizeName(
                    ArtistNamePolicy.resolve(song.artistName, song.albumArtistName, useAlbumArtistFallback),
                ) ?: return listOf(Artist.UNKNOWN)
            return listOf(resolved)
        }
        return TagSplitResolver.artistNames(song, settings, useAlbumArtistFallback).ifEmpty { listOf(Artist.UNKNOWN) }
    }

    /**
     * Legacy fallback split of a stored artist string: configured separators plus the documented
     * legacy joiners. Only used for songs that are no longer in the library.
     */
    fun legacyArtistNames(
        recordedArtistName: String?,
        recordedAlbumArtistName: String? = null,
    ): List<String> {
        val resolved =
            ArtistNamePolicy.resolve(recordedArtistName, recordedAlbumArtistName, useAlbumArtistFallback)
        val normalized = TagSplitPolicy.normalizeName(resolved) ?: return emptyList()
        if (!settings.isEnabled(TagSplitField.Artist)) return listOf(normalized)
        return splitLegacyValue(normalized)
    }

    /**
     * Splits a legacy fallback string locally instead of calling the global [TagSplitPolicy] cache
     * with a different separator signature, which would evict the configured split cache.
     */
    private fun splitLegacyValue(normalizedValue: String): List<String> {
        var parts = listOf(normalizedValue)
        legacySeparators
            .sortedByDescending { it.length }
            .forEach { separator ->
                parts = parts.flatMap { part -> part.split(separator, ignoreCase = true) }
            }
        return parts
            .mapNotNull { TagSplitPolicy.normalizeName(it) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .ifEmpty { listOf(normalizedValue) }
    }

    /** Artist names of a played song: current song when present, recorded string otherwise. */
    fun artistNamesForPlay(
        songId: Long,
        recordedArtistName: String?,
    ): List<String> = songsById[songId]?.let(::currentArtistNames) ?: legacyArtistNames(recordedArtistName)

    fun displayCurrentArtist(song: Song): String = currentArtistNames(song).joinToString(DISPLAY_SEPARATOR)

    fun displayLegacyArtist(
        recordedArtistName: String?,
        recordedAlbumArtistName: String? = null,
    ): String = legacyArtistNames(recordedArtistName, recordedAlbumArtistName).joinToString(DISPLAY_SEPARATOR)

    /** Builds the same artist identity the Artists list uses (real or synthetic split id). */
    fun artistForName(name: String): Artist? {
        val key = TagSplitPolicy.key(name) ?: return null
        artistsByKey[key]?.let { return it }
        val displayName = displayNamesByKey[key] ?: TagSplitPolicy.normalizeName(name) ?: return null
        val artist = buildArtist(displayName, songsByArtistKey[key].orEmpty())
        artistsByKey[key] = artist
        return artist
    }

    /** Merges per-song play rows into split artist totals with current-library identities. */
    fun aggregateArtistPlays(rows: List<ProfileArtistPlay>): List<ProfileArtistAggregate> {
        val merged = LinkedHashMap<String, MergedArtist>()
        rows.forEach { row ->
            if (row.playCount <= 0L) return@forEach
            artistNamesForPlay(row.songId, row.recordedArtistName).forEach { name ->
                val key = TagSplitPolicy.key(name) ?: return@forEach
                val displayName = canonicalName(key, name)
                merged.getOrPut(key) { MergedArtist(displayName) }.playCount += row.playCount
            }
        }
        val aggregates =
            merged.map { (key, entry) ->
                ProfileArtistAggregate(
                    name = entry.name,
                    artist = artistForName(entry.name),
                    playCount = entry.playCount,
                    inLibrary = songsByArtistKey[key]?.isNotEmpty() == true,
                )
            }
        // Ghost mode hides ghosted songs from the library; an artist left with no visible song is
        // hidden just like the repository artist stats do.
        return if (GhostMode.isFilteringActive) aggregates.filter { it.inLibrary } else aggregates
    }

    /**
     * Resolves per-song first plays into split artist discovery dates. Each split part inherits
     * the earliest play of its current song (or of the recorded legacy string for missing songs).
     */
    fun expandFirstPlays(rows: List<ArtistFirstPlayBySong>): List<ArtistFirstPlay> {
        val byKey = LinkedHashMap<String, ArtistFirstPlay>()
        rows.forEach { row ->
            artistNamesForPlay(row.songId, row.artistName).forEach { name ->
                val key = TagSplitPolicy.key(name) ?: return@forEach
                val displayName = canonicalName(key, name)
                val existing = byKey[key]
                if (existing == null || row.firstPlayedAt < existing.firstPlayedAt) {
                    byKey[key] = ArtistFirstPlay(displayName, row.firstPlayedAt)
                }
            }
        }
        return byKey.values.sortedWith(compareBy<ArtistFirstPlay> { it.firstPlayedAt }.thenBy { it.artistName })
    }

    private fun canonicalName(
        key: String,
        fallback: String,
    ): String = displayNamesByKey[key] ?: fallback

    private fun buildArtist(
        name: String,
        songs: List<Song>,
    ): Artist {
        val filterSingles = Preferences.ignoreSingles
        val key = TagSplitPolicy.key(name) ?: return Artist.empty
        if (songs.isEmpty()) {
            val syntheticId =
                TagSplitPolicy.artistIdForName(name).also { id ->
                    if (id > 0) TagSplitPolicy.rememberSplitArtist(id, name)
                }
            return Artist(id = syntheticId, albums = emptyList(), filterSingles = filterSingles, nameOverride = name)
        }
        val singleId = songs.map { it.artistId }.distinct().singleOrNull()
        val untouched =
            singleId != null &&
                singleId >= 0 &&
                songs.all { song ->
                    TagSplitPolicy.key(song.artistName) == key &&
                        TagSplitPolicy.key(
                            ArtistNamePolicy.resolve(song.artistName, song.albumArtistName, useAlbumArtistFallback),
                        ) == key
                }
        val artistId =
            if (untouched) {
                singleId
            } else {
                TagSplitPolicy.artistIdForName(name).also { id ->
                    if (id > 0) TagSplitPolicy.rememberSplitArtist(id, name)
                }
            }
        val albums =
            songs.groupBy { it.albumId }.values.map { albumSongs ->
                val sorted =
                    albumSongs.sortedWith(
                        compareBy<Song> { it.discNumber }.thenBy { it.trackNumber }.thenBy { it.title },
                    )
                Album(
                    id = sorted.first().albumId,
                    artistName = sorted.first().artistName,
                    albumArtistName = sorted.first().albumArtistName,
                    year = sorted.first().year,
                    firstSongIndex = 0,
                    songs = sorted,
                )
            }
        return Artist(id = artistId, albums = albums, filterSingles = filterSingles, nameOverride = name)
    }

    private class MergedArtist(
        val name: String,
        var playCount: Long = 0L,
    )

    companion object {
        /**
         * Documented legacy artist joiners stored in old Room rows before the library switched to
         * its configured separator. They are applied only to fallback strings of missing songs,
         * never to current tags or global splitting (genres such as "Rap/Hip Hop" stay intact).
         */
        private val LEGACY_ARTIST_SEPARATORS = listOf("/", "\\")
        private const val DISPLAY_SEPARATOR = ", "
    }
}
