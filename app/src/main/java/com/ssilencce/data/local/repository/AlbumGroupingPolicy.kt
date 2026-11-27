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

import com.ssilencce.core.model.AlbumMergeField
import com.ssilencce.core.model.ArtistNamePolicy
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences
import java.util.Locale

/** Album name plus the optional fields that make two songs part of the same album. */
data class AlbumIdentity(
    /** Normalised (trimmed, whitespace-collapsed, lower-case) album name. */
    val albumName: String,
    val albumArtist: String?,
    val year: Int,
    val folder: String?,
)

sealed class AlbumGroupKey {
    /** The platform album index; used while the merge strategy is off. */
    data class MediaStoreAlbum(
        val albumId: Long,
    ) : AlbumGroupKey()

    /** A user-defined album identity; may span several MediaStore albums or split one. */
    data class MergedAlbum(
        val identity: AlbumIdentity,
    ) : AlbumGroupKey()
}

data class AlbumGroupingStrategy(
    val mergeByName: Boolean,
    val fields: Set<AlbumMergeField>,
) {
    companion object {
        /**
         * Reads the current preference snapshot once per grouping pass so libraries with many
         * songs do not hit SharedPreferences for every song.
         */
        fun current(): AlbumGroupingStrategy =
            AlbumGroupingStrategy(
                mergeByName = Preferences.albumMergeByName,
                fields = Preferences.albumMergeFields,
            )
    }
}

/**
 * Single source of truth for album equality.
 *
 * With the merge strategy off, songs are grouped by their MediaStore album id (the historical
 * behaviour). With it on, the album name always takes part and the user-selected [AlbumMergeField]s
 * are added to the identity. Merged groups use a deterministic synthetic (negative) album id so
 * album detail, covers and Android Auto can resolve the same group without a database change.
 */
object AlbumGroupingPolicy {
    private const val MAX_CACHED_IDENTITIES = 1024
    private val whitespace = Regex("\\s+")

    private val cachedIdentities =
        object : LinkedHashMap<Long, AlbumIdentity>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, AlbumIdentity>?): Boolean = size > MAX_CACHED_IDENTITIES
        }

    fun isIdentityAlbumId(albumId: Long): Boolean = albumId < -1L

    fun groupKey(
        song: Song,
        strategy: AlbumGroupingStrategy,
    ): AlbumGroupKey {
        val identity = identityKey(song, strategy) ?: return AlbumGroupKey.MediaStoreAlbum(song.albumId)
        return AlbumGroupKey.MergedAlbum(identity)
    }

    fun identityKey(
        song: Song,
        strategy: AlbumGroupingStrategy,
    ): AlbumIdentity? {
        if (!strategy.mergeByName) return null
        val albumName = normalizeName(song.albumName)
        // Unknown/empty tags are a placeholder, not a meaningful album name; keep them apart.
        if (albumName.isEmpty() || albumName == normalizeName(Album.UNKNOWN_ALBUM_DISPLAY_NAME)) {
            return null
        }
        return AlbumIdentity(
            albumName = albumName,
            albumArtist = if (AlbumMergeField.AlbumArtist in strategy.fields) albumArtistKey(song) else null,
            year = if (AlbumMergeField.Year in strategy.fields) song.year else 0,
            folder = if (AlbumMergeField.Folder in strategy.fields) folderPath(song) else null,
        )
    }

    /** Album-detail navigation id for a song under the current strategy. */
    fun albumIdFor(song: Song): Long {
        val identity = identityKey(song, AlbumGroupingStrategy.current()) ?: return song.albumId
        return identityAlbumId(identity)
    }

    /** Stable id for a merged album, cached so album-by-id lookups do not rescan the library. */
    fun identityAlbumId(identity: AlbumIdentity): Long {
        val albumId = identityHash(identity)
        synchronized(cachedIdentities) {
            cachedIdentities[albumId] = identity
        }
        return albumId
    }

    fun cachedIdentity(albumId: Long): AlbumIdentity? = synchronized(cachedIdentities) { cachedIdentities[albumId] }

    private fun albumArtistKey(song: Song): String? {
        val albumArtist = song.albumArtistName?.takeUnless { ArtistNamePolicy.isMissing(it) }
        val artistName = song.artistName.takeUnless { ArtistNamePolicy.isMissing(it) }
        return (albumArtist ?: artistName)?.let(::normalizeName)
    }

    private fun folderPath(song: Song): String? = song.data.substringBeforeLast('/', missingDelimiterValue = "").takeIf { it.isNotEmpty() }

    private fun normalizeName(value: String): String = value.trim().replace(whitespace, " ").lowercase(Locale.ROOT)

    private fun identityHash(identity: AlbumIdentity): Long {
        val value =
            buildString {
                append(identity.albumName)
                append('\u0000')
                append(identity.albumArtist.orEmpty())
                append('\u0000')
                append(identity.year)
                append('\u0000')
                append(identity.folder.orEmpty())
            }
        // Same FNV-1a shape as the extra-format ids but a different basis, mapped to ids below -1
        // so they can never collide with a MediaStore album id.
        var hash = -0x2e8ba2e8ba2e8ba3L
        for (character in value) {
            hash = hash xor character.code.toLong()
            hash *= 0x100000001b3L
        }
        return -((hash and 0x3FFFFFFFFFFFFFFFL) + 2L)
    }
}
