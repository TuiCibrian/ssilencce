package com.ssilencce.coil

import android.content.Context
import android.widget.ImageView
import coil3.load
import coil3.request.ImageRequest
import coil3.request.error
import coil3.request.placeholder
import coil3.size.ViewSizeResolver
import com.ssilencce.R
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.Song
import com.ssilencce.ui.component.views.getPlaceholderDrawable

val DEFAULT_ARTIST_IMAGE: Int = R.drawable.ic_artist_24dp
val DEFAULT_SONG_IMAGE: Int = R.drawable.ic_music_note_24dp
val DEFAULT_ALBUM_IMAGE: Int = R.drawable.ic_album_24dp
val DEFAULT_PLAYLIST_IMAGE: Int = R.drawable.ic_playlist_play_24dp
val DEFAULT_GENRE_IMAGE: Int = R.drawable.ic_radio_24dp
val DEFAULT_YEAR_IMAGE: Int = R.drawable.ic_event_24dp

private typealias RequestBuilder = ImageRequest.Builder

fun RequestBuilder.placeholderDrawableRes(
    context: Context,
    foregroundRes: Int,
) = placeholder(context.getPlaceholderDrawable(foregroundRes))
    .error(context.getPlaceholderDrawable(foregroundRes))

fun ImageView.songImage(
    song: Song?,
    builder: ImageRequest.Builder.() -> Unit = {},
) = load(song) {
    // Decode at the ImageView's laid-out pixel size instead of Size.ORIGINAL; callers can
    // override size() (for example the lock-screen cover) after this default.
    size(ViewSizeResolver(this@songImage))
    placeholderDrawableRes(context, DEFAULT_SONG_IMAGE)
    builder()
}

fun ImageView.albumImage(
    album: Album?,
    builder: ImageRequest.Builder.() -> Unit = {},
) = load(album) {
    size(ViewSizeResolver(this@albumImage))
    placeholderDrawableRes(context, DEFAULT_ALBUM_IMAGE)
    builder()
}

fun ImageView.artistImage(
    artist: Artist?,
    builder: ImageRequest.Builder.() -> Unit = {},
) = load(artist) {
    size(ViewSizeResolver(this@artistImage))
    placeholderDrawableRes(context, DEFAULT_ARTIST_IMAGE)
    builder()
}

fun ImageView.playlistImage(
    playlist: PlaylistWithSongs?,
    builder: ImageRequest.Builder.() -> Unit = {},
) = load(playlist) {
    size(ViewSizeResolver(this@playlistImage))
    placeholderDrawableRes(context, DEFAULT_PLAYLIST_IMAGE)
    builder()
}
