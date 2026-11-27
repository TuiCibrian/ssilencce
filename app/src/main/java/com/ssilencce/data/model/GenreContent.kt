package com.ssilencce.data.model

data class GenreContent(
    val songs: List<Song>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val albumArtists: List<Artist> = emptyList(),
    val composers: List<Artist> = emptyList(),
)
