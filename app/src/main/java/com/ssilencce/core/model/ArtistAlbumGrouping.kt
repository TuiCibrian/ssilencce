package com.ssilencce.core.model

import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist

/**
 * Separates the albums of a regular artist into the albums where the artist is the album artist
 * and the albums where the artist only appears as a track artist.
 *
 * Album-artist and composer details are not split: every album already belongs to the requested
 * artist, so the appearance group stays empty and the album list is unchanged.
 */
data class ArtistAlbumGrouping(
    val albums: List<Album>,
    val appearances: List<Album>,
)

object ArtistAlbumGroupingPolicy {
    fun group(artist: Artist): ArtistAlbumGrouping {
        if (artist.isAlbumArtist || artist.isComposer || artist.id == Artist.VARIOUS_ARTISTS_ID) {
            return ArtistAlbumGrouping(artist.sortedAlbums, emptyList())
        }
        val artistName = artist.name.trim()
        val (albums, appearances) =
            artist.sortedAlbums.partition { album ->
                val albumArtistName = album.albumArtistName?.trim()
                albumArtistName.isNullOrEmpty() || albumArtistName.equals(artistName, ignoreCase = true)
            }
        return ArtistAlbumGrouping(albums, appearances)
    }
}
