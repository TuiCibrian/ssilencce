package com.ssilencce.core.model.shuffle

import com.ssilencce.core.model.sort.SortKey

/**
 * Entities that Advance Shuffle can shuffle while keeping their songs in order.
 *
 * The preference key and default key are owned here so the runtime lookup and the current-order
 * defaults cannot drift apart. The settings XML uses the same key strings; keep them in sync.
 * Defaults reproduce the order that was hardcoded before the per-entity order settings existed.
 */
enum class ShuffleGroupEntity(
    val preferenceKey: String,
    val defaultSortKey: SortKey,
) {
    Album("shuffle_album_song_order", SortKey.Track),
    Artist("shuffle_artist_song_order", SortKey.Name),
    AlbumArtist("shuffle_album_artist_song_order", SortKey.Name),
    Composer("shuffle_composer_song_order", SortKey.Name),
    Genre("shuffle_genre_song_order", SortKey.Path),
    Folder("shuffle_folder_song_order", SortKey.Path),
}
