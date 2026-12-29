package com.ssilencce.core.model.shuffle

import com.ssilencce.R

enum class SpecialShuffleMode(
    val iconRes: Int,
    val titleRes: Int,
    val descriptionRes: Int,
    val composerDependent: Boolean = false,
) {
    PureRandom(
        R.drawable.ic_pure_random_24dp,
        R.string.shuffle_mode_pure_random,
        R.string.shuffle_mode_pure_random_description,
    ),
    MostPlayed(
        R.drawable.ic_trending_up_24dp,
        R.string.shuffle_mode_most_played,
        R.string.shuffle_mode_most_played_description,
    ),
    MostPlayedArtists(
        R.drawable.ic_artist_24dp,
        R.string.shuffle_mode_most_played_artists,
        R.string.shuffle_mode_most_played_artists_description,
    ),
    MostPlayedAlbums(
        R.drawable.ic_album_24dp,
        R.string.shuffle_mode_most_played_albums,
        R.string.shuffle_mode_most_played_albums_description,
    ),
    MostPlayedAlbumArtists(
        R.drawable.ic_album_artist_24dp,
        R.string.shuffle_mode_most_played_album_artists,
        R.string.shuffle_mode_most_played_album_artists_description,
    ),
    MostPlayedComposers(
        R.drawable.ic_person_24dp,
        R.string.shuffle_mode_most_played_composers,
        R.string.shuffle_mode_most_played_composers_description,
        composerDependent = true,
    ),
    FavoriteSongs(
        R.drawable.ic_favorite_outline_24dp,
        R.string.shuffle_mode_favorite_songs,
        R.string.shuffle_mode_favorite_songs_description,
    ),
    ForgottenSongs(
        R.drawable.ic_trending_down_24dp,
        R.string.shuffle_mode_forgotten_songs,
        R.string.shuffle_mode_forgotten_songs_description,
    ),
    RecentlyAdded(
        R.drawable.ic_library_add_24dp,
        R.string.shuffle_mode_recently_added,
        R.string.shuffle_mode_recently_added_description,
    ),
    Combined(
        R.drawable.ic_smart_mix_24dp,
        R.string.shuffle_mode_combined,
        R.string.shuffle_mode_combined_description,
    ),
}
