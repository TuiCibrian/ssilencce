/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.media3.common.MediaItem
import com.ssilencce.core.model.filesystem.FileSystemQuery
import com.ssilencce.data.SearchFilter
import com.ssilencce.data.local.room.PlayCountEntity
import com.ssilencce.data.local.room.PlaylistEntity
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.local.room.SongEntity
import com.ssilencce.data.model.Album
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.ArtistPlayStat
import com.ssilencce.data.model.ContentType
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.GenreContent
import com.ssilencce.data.model.ListeningPeriod
import com.ssilencce.data.model.Playlist
import com.ssilencce.data.model.ReleaseYear
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.SongPlayStat
import com.ssilencce.data.model.Suggestion
import com.ssilencce.data.model.network.LoginParams
import com.ssilencce.data.model.network.LoginState
import com.ssilencce.data.model.network.ScrobblingResult
import com.ssilencce.data.model.network.ScrobblingService
import com.ssilencce.data.model.search.SearchQuery
import com.ssilencce.data.remote.deezer.model.DeezerAlbum
import com.ssilencce.data.remote.deezer.model.DeezerArtist
import com.ssilencce.data.remote.deezer.model.DeezerTrack
import com.ssilencce.data.remote.lastfm.model.LastFmAlbum
import com.ssilencce.data.remote.lastfm.model.LastFmArtist
import com.ssilencce.data.remote.musicbrainz.model.MusicBrainzRecording
import com.ssilencce.data.remote.musicbrainz.model.MusicBrainzSearchResponse
import com.ssilencce.util.Preferences
import kotlinx.coroutines.flow.Flow
import java.io.File

const val MAX_ITEMS_PER_CHUNK = 900

interface Repository {
    suspend fun allSongs(): List<Song>

    suspend fun ghostSongs(): List<Song>

    suspend fun ghostSongs(query: String): List<Song>

    suspend fun allAlbums(): List<Album>

    suspend fun allArtists(): List<Artist>

    suspend fun allAlbumArtists(): List<Artist>

    suspend fun allComposers(): List<Artist>

    suspend fun allGenres(): List<Genre>

    suspend fun allYears(): List<ReleaseYear>

    suspend fun allFolders(): FileSystemQuery

    suspend fun filesInPath(path: String): FileSystemQuery

    /** Invalidates the cached folder hierarchy built by the last library scan. */
    fun invalidateFolderCache()

    suspend fun playlistSongs(playlistId: Long): List<SongEntity>

    suspend fun devicePlaylists(): List<Playlist>

    suspend fun devicePlaylistSongs(playlist: Playlist): List<Song>

    suspend fun devicePlaylist(playlistId: Long): Playlist

    suspend fun playlistsWithSongs(): List<PlaylistWithSongs>

    suspend fun playlistsWithSongs(sorted: Boolean): List<PlaylistWithSongs>

    suspend fun searchPlaylists(searchQuery: String): List<PlaylistWithSongs>

    suspend fun playlistWithSongs(playlistId: Long): PlaylistWithSongs

    fun playlistWithSongsObservable(playlistId: Long): LiveData<PlaylistWithSongs>

    suspend fun isSongFavorite(songId: Long): Boolean

    suspend fun favoriteSongs(): List<Song>

    fun favoriteSongsFlow(): Flow<List<Song>>

    suspend fun favoritePlaylist(): PlaylistEntity

    suspend fun checkFavoritePlaylist(): PlaylistEntity?

    suspend fun toggleFavorite(song: Song): Boolean

    suspend fun findSongsInFavorites(songs: List<Song>): List<SongEntity>

    suspend fun findSongInPlaylist(
        playlistId: Long,
        song: Song,
    ): SongEntity?

    suspend fun findSongsInPlaylist(
        playlistId: Long,
        songs: List<Song>,
    ): List<SongEntity>

    fun checkPlaylistExists(playListId: Long): LiveData<Boolean>

    suspend fun checkPlaylistExists(playlistName: String): List<PlaylistEntity>

    suspend fun checkSongExistInPlaylist(
        playlistEntity: PlaylistEntity,
        song: Song,
    ): Boolean

    suspend fun createPlaylist(playlistEntity: PlaylistEntity): Long

    suspend fun createPlaylistWithSongsIfNameFree(
        playlist: PlaylistEntity,
        songs: List<Song>,
    ): Long

    suspend fun replacePlaylistContentsIfEligible(
        playlistId: Long,
        expectedName: String,
        favoritesName: String,
        songs: List<Song>,
    ): Boolean

    suspend fun playlists(): List<PlaylistEntity>

    suspend fun deletePlaylists(playlists: List<PlaylistEntity>)

    suspend fun renamePlaylist(
        playlistId: Long,
        name: String,
    )

    suspend fun updatePlaylist(playlist: PlaylistEntity)

    suspend fun insertSongsInPlaylist(songs: List<SongEntity>)

    suspend fun deleteSongsInPlaylist(songs: List<SongEntity>)

    suspend fun deleteSong(songId: Long): Song

    suspend fun deleteSongs(songs: List<Song>)

    suspend fun deleteMissingContent()

    suspend fun findMissingSongs(): List<Song>

    suspend fun removeMissingSongs(songs: List<Song>): MissingSongsCleanupResult

    suspend fun albumById(albumId: Long): Album

    suspend fun albumByIdAsync(albumId: Long): Album

    suspend fun similarAlbums(album: Album): List<Album>

    fun artistById(artistId: Long): Artist

    fun albumArtistByName(name: String): Artist

    fun composerByName(name: String): Artist

    suspend fun similarAlbumArtists(artist: Artist): List<Artist>

    fun songById(songId: Long): Song

    suspend fun songsByGenre(genreId: Long): List<Song>

    suspend fun genreContent(genreId: Long): GenreContent

    fun songByGenre(genreId: Long): Song

    suspend fun genreBySong(song: Song): Genre

    suspend fun genreNameById(genreId: Long): String?

    fun invalidateGenreCache()

    suspend fun yearById(year: Int): ReleaseYear

    suspend fun songsByYear(year: Int): List<Song>

    suspend fun folderByPath(path: String): Folder

    suspend fun songsByUri(uri: Uri): List<Song>

    suspend fun songsByMediaItems(mediaItems: List<MediaItem>): Pair<List<Song>, List<MediaItem>>

    suspend fun songByMediaItem(mediaItem: MediaItem?): Song

    suspend fun songsByFolder(
        folderPath: String,
        includeSubfolders: Boolean,
    ): List<Song>

    suspend fun songByFilePath(
        path: String,
        ignoreBlacklist: Boolean,
    ): Song

    suspend fun homeSuggestions(): List<Suggestion>

    suspend fun topArtistsSuggestion(): Suggestion

    suspend fun topAlbumsSuggestion(): Suggestion

    suspend fun recentArtistsSuggestion(): Suggestion

    suspend fun recentAlbumsSuggestion(): Suggestion

    suspend fun favoritesSuggestion(): Suggestion

    suspend fun recommendedSongSuggestion(): Suggestion

    suspend fun recentSongs(): List<Song>

    suspend fun topArtists(): List<Artist>

    suspend fun recentArtists(): List<Artist>

    suspend fun topAlbums(): List<Album>

    suspend fun recentAlbums(): List<Album>

    suspend fun playCountSongs(): List<Song>

    fun playCountSongsFlow(): Flow<List<Song>>

    fun playCountSongsFlow(period: ListeningPeriod): Flow<List<Song>>

    suspend fun playCountSongs(period: ListeningPeriod): List<Song>

    suspend fun songPlayStats(period: ListeningPeriod): List<SongPlayStat>

    suspend fun songPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<SongPlayStat>

    suspend fun artistPlayStats(period: ListeningPeriod): List<ArtistPlayStat>

    suspend fun artistPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistPlayStat>

    fun artistPlayStatsFlow(period: ListeningPeriod): Flow<List<ArtistPlayStat>>

    suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity>

    suspend fun findSongInPlayCount(songId: Long): PlayCountEntity?

    suspend fun insertOrIncrementPlayCount(
        song: Song,
        timePlayed: Long,
    )

    suspend fun insertOrIncrementSkipCount(song: Song)

    suspend fun clearPlayCount()

    suspend fun upsertSongInHistory(currentSong: Song)

    suspend fun deleteSongInHistory(songId: Long)

    suspend fun deleteSongsInHistory(songIds: List<Long>)

    suspend fun clearSongHistory()

    suspend fun historySongs(): List<Song>

    fun historySongsFlow(): Flow<List<Song>>

    suspend fun notRecentlyPlayedSongs(): List<Song>

    suspend fun initializeBlacklist()

    suspend fun search(
        query: SearchQuery,
        filter: SearchFilter?,
    ): List<Any>

    suspend fun searchSongs(query: String): List<Song>

    fun getLoginState(service: ScrobblingService): Flow<LoginState>

    suspend fun loginToService(
        service: ScrobblingService,
        params: LoginParams,
    )

    suspend fun logoutFromService(service: ScrobblingService)

    suspend fun scrobble(
        service: ScrobblingService,
        song: Song,
        timestamp: Long,
    ): ScrobblingResult

    suspend fun updateNowPlaying(
        service: ScrobblingService,
        song: Song,
    ): ScrobblingResult

    suspend fun deezerTrack(
        artist: String,
        title: String,
    ): DeezerTrack?

    suspend fun deezerArtist(
        name: String,
        limit: Int,
        index: Int,
    ): DeezerArtist?

    suspend fun deezerAlbum(
        artist: String,
        name: String,
    ): DeezerAlbum?

    suspend fun musicBrainzRecording(
        title: String,
        artist: String,
    ): MusicBrainzSearchResponse?

    suspend fun musicBrainzRecordingDetails(id: String): MusicBrainzRecording?

    suspend fun artistInfo(
        name: String,
        lang: String?,
        cache: String?,
    ): LastFmArtist?

    suspend fun albumInfo(
        artist: String,
        album: String,
        lang: String?,
    ): LastFmAlbum?
}

class RealRepository(
    private val context: Context,
    private val songRepository: SongRepository,
    private val albumRepository: AlbumRepository,
    private val artistRepository: ArtistRepository,
    private val genreRepository: GenreRepository,
    private val smartRepository: SmartRepository,
    private val specialRepository: SpecialRepository,
    private val playlistRepository: PlaylistRepository,
    private val searchRepository: SearchRepository,
    private val networkRepository: NetworkRepository,
) : Repository {
    override suspend fun allSongs(): List<Song> = songRepository.songs()

    override suspend fun ghostSongs(): List<Song> = songRepository.ghostSongs()

    override suspend fun ghostSongs(query: String): List<Song> = songRepository.ghostSongs(query)

    override suspend fun allAlbums(): List<Album> = albumRepository.albums()

    override suspend fun allArtists(): List<Artist> = artistRepository.artists()

    override suspend fun allAlbumArtists(): List<Artist> = artistRepository.albumArtists()

    override suspend fun allComposers(): List<Artist> = artistRepository.composers()

    override suspend fun allGenres(): List<Genre> = genreRepository.genres()

    override suspend fun allYears(): List<ReleaseYear> = specialRepository.releaseYears()

    override suspend fun allFolders(): FileSystemQuery = specialRepository.musicFolders()

    override suspend fun filesInPath(path: String): FileSystemQuery = specialRepository.musicFilesInPath(path)

    override fun invalidateFolderCache() = specialRepository.invalidateFolderCache()

    override suspend fun playlistSongs(playlistId: Long): List<SongEntity> = playlistRepository.playlistSongs(playlistId)

    override suspend fun devicePlaylists(): List<Playlist> = playlistRepository.devicePlaylists()

    override suspend fun devicePlaylistSongs(playlist: Playlist): List<Song> = playlistRepository.devicePlaylistSongs(playlist.id)

    override suspend fun devicePlaylist(playlistId: Long): Playlist = playlistRepository.devicePlaylist(playlistId)

    override suspend fun playlistsWithSongs(): List<PlaylistWithSongs> = playlistRepository.playlistsWithSongs()

    override suspend fun playlistsWithSongs(sorted: Boolean): List<PlaylistWithSongs> = playlistRepository.playlistsWithSongs(sorted)

    override suspend fun searchPlaylists(searchQuery: String): List<PlaylistWithSongs> = playlistRepository.searchPlaylists(searchQuery)

    override suspend fun playlistWithSongs(playlistId: Long): PlaylistWithSongs = playlistRepository.playlistWithSongs(playlistId)

    override fun playlistWithSongsObservable(playlistId: Long): LiveData<PlaylistWithSongs> = playlistRepository.playlistWithSongsObservable(playlistId)

    override suspend fun isSongFavorite(songId: Long): Boolean = playlistRepository.isSongFavorite(songId)

    override suspend fun favoriteSongs(): List<Song> = playlistRepository.favoriteSongs()

    override fun favoriteSongsFlow(): Flow<List<Song>> = playlistRepository.favoriteSongsFlow()

    override suspend fun favoritePlaylist(): PlaylistEntity = playlistRepository.favoritePlaylist()

    override suspend fun checkFavoritePlaylist(): PlaylistEntity? = playlistRepository.checkFavoritePlaylist()

    override suspend fun toggleFavorite(song: Song): Boolean = playlistRepository.toggleFavorite(song)

    override suspend fun findSongsInFavorites(songs: List<Song>): List<SongEntity> = playlistRepository.findSongsInFavorites(songs)

    override suspend fun findSongInPlaylist(
        playlistId: Long,
        song: Song,
    ): SongEntity? = playlistRepository.findSongInPlaylist(playlistId, song)

    override suspend fun findSongsInPlaylist(
        playlistId: Long,
        songs: List<Song>,
    ): List<SongEntity> = playlistRepository.findSongsInPlaylist(playlistId, songs)

    override fun checkPlaylistExists(playListId: Long): LiveData<Boolean> = playlistRepository.checkPlaylistExists(playListId)

    override suspend fun checkPlaylistExists(playlistName: String): List<PlaylistEntity> = playlistRepository.checkPlaylistExists(playlistName)

    override suspend fun checkSongExistInPlaylist(
        playlistEntity: PlaylistEntity,
        song: Song,
    ): Boolean = playlistRepository.checkSongExistInPlaylist(playlistEntity, song)

    override suspend fun createPlaylist(playlistEntity: PlaylistEntity): Long = playlistRepository.createPlaylist(playlistEntity)

    override suspend fun createPlaylistWithSongsIfNameFree(
        playlist: PlaylistEntity,
        songs: List<Song>,
    ): Long = playlistRepository.createPlaylistWithSongsIfNameFree(playlist, songs)

    override suspend fun replacePlaylistContentsIfEligible(
        playlistId: Long,
        expectedName: String,
        favoritesName: String,
        songs: List<Song>,
    ): Boolean = playlistRepository.replacePlaylistContentsIfEligible(playlistId, expectedName, favoritesName, songs)

    override suspend fun playlists(): List<PlaylistEntity> = playlistRepository.playlists()

    override suspend fun deletePlaylists(playlists: List<PlaylistEntity>) = playlistRepository.deletePlaylists(playlists)

    override suspend fun renamePlaylist(
        playlistId: Long,
        name: String,
    ) = playlistRepository.renamePlaylistEntity(playlistId, name)

    override suspend fun updatePlaylist(playlist: PlaylistEntity) = playlistRepository.updatePlaylist(playlist)

    override suspend fun insertSongsInPlaylist(songs: List<SongEntity>) = playlistRepository.insertSongs(songs)

    override suspend fun deleteSongsInPlaylist(songs: List<SongEntity>) = playlistRepository.deleteSongsFromPlaylist(songs)

    override suspend fun deleteSong(songId: Long): Song {
        val song = songRepository.song(songId)
        if (song != Song.emptySong) {
            playlistRepository.deleteSongFromAllPlaylists(songId)
            smartRepository.deleteSongInHistory(songId)
            smartRepository.deleteSongInPlayCount(songId)
        }
        return song
    }

    override suspend fun deleteSongs(songs: List<Song>) {
        val deletableIds = songs.filterNot { it == Song.emptySong }.map { it.id }
        if (deletableIds.isEmpty()) return

        playlistRepository.deleteSongsFromAllPlaylists(deletableIds)
        smartRepository.deleteSongsInHistory(deletableIds)
        smartRepository.deleteSongsInPlayCount(deletableIds)
    }

    override suspend fun deleteMissingContent() {
        // Clean up playlists
        val playlists = playlistRepository.playlistsWithSongs()
        playlists.forEach { playlistWithSongs ->
            val missingSongs =
                playlistWithSongs.songs.filterNot {
                    File(it.data).exists()
                }
            playlistRepository.deleteSongsFromPlaylist(missingSongs)
        }
    }

    override suspend fun findMissingSongs(): List<Song> = songRepository.songs().filterNot { File(it.data).exists() }.distinctBy { it.id }

    override suspend fun removeMissingSongs(songs: List<Song>): MissingSongsCleanupResult {
        val missing = songs.filter { it.id != Song.emptySong.id }.distinctBy { it.id }
        if (missing.isEmpty()) {
            return MissingSongsCleanupResult(
                missingSongs = 0,
                playlistEntries = 0,
                playCountEntries = 0,
                playEventEntries = 0,
                historyEntries = 0,
            )
        }
        val ids = missing.map { it.id }
        val playlistEntries = playlistRepository.countSongsInAllPlaylists(ids)
        val playCountEntries = smartRepository.findSongsInPlayCount(missing).size
        val playEventEntries = smartRepository.countSongsInPlayEvents(ids)
        val historyEntries = smartRepository.countSongsInHistory(ids)

        playlistRepository.deleteSongsFromAllPlaylists(ids)
        smartRepository.deleteSongsInPlayCount(ids)
        smartRepository.deleteSongsInPlayEvents(ids)
        smartRepository.deleteSongsInHistory(ids)

        return MissingSongsCleanupResult(
            missingSongs = missing.size,
            playlistEntries = playlistEntries,
            playCountEntries = playCountEntries,
            playEventEntries = playEventEntries,
            historyEntries = historyEntries,
        )
    }

    override suspend fun albumById(albumId: Long): Album = albumRepository.album(albumId)

    override suspend fun albumByIdAsync(albumId: Long): Album = albumRepository.album(albumId)

    override suspend fun similarAlbums(album: Album): List<Album> = albumRepository.similarAlbums(album)

    override fun artistById(artistId: Long): Artist = artistRepository.artist(artistId)

    override fun albumArtistByName(name: String): Artist = artistRepository.albumArtist(name)

    override fun composerByName(name: String): Artist = artistRepository.composer(name)

    override suspend fun similarAlbumArtists(artist: Artist): List<Artist> = artistRepository.similarAlbumArtists(artist)

    override fun songById(songId: Long): Song = songRepository.song(songId)

    override suspend fun songsByGenre(genreId: Long): List<Song> = genreRepository.songs(genreId)

    override suspend fun genreContent(genreId: Long): GenreContent {
        val songs = genreRepository.songs(genreId)
        val albums =
            albumRepository
                .splitIntoAlbums(songs)
                .filter { it.songCount >= Preferences.minimumSongCountForAlbum }
        val artists = artistRepository.artistsForSongs(songs)
        val albumArtists = artistRepository.albumArtistsForSongs(songs)
        val composers = artistRepository.composersForSongs(songs)
        return GenreContent(songs, albums, artists, albumArtists, composers)
    }

    override fun songByGenre(genreId: Long): Song = genreRepository.song(genreId)

    override suspend fun genreBySong(song: Song): Genre = genreRepository.genre(song)

    override suspend fun genreNameById(genreId: Long): String? = genreRepository.genreName(genreId)

    override fun invalidateGenreCache() = genreRepository.invalidateCache()

    override suspend fun yearById(year: Int): ReleaseYear = specialRepository.releaseYear(year)

    override suspend fun songsByYear(year: Int): List<Song> = specialRepository.songsByYear(year, null)

    override suspend fun folderByPath(path: String): Folder = specialRepository.folderByPath(path)

    override suspend fun songsByUri(uri: Uri): List<Song> = songRepository.songsByUri(uri)

    override suspend fun songsByMediaItems(mediaItems: List<MediaItem>): Pair<List<Song>, List<MediaItem>> = songRepository.songsByMediaItems(mediaItems)

    override suspend fun songByMediaItem(mediaItem: MediaItem?): Song = songRepository.songByMediaItem(mediaItem)

    override suspend fun songsByFolder(
        folderPath: String,
        includeSubfolders: Boolean,
    ) = specialRepository.songsByFolder(folderPath, includeSubfolders)

    override suspend fun songByFilePath(
        path: String,
        ignoreBlacklist: Boolean,
    ) = songRepository.songByFilePath(path, ignoreBlacklist)

    override suspend fun homeSuggestions(): List<Suggestion> =
        listOf(
            topArtistsSuggestion(),
            topAlbumsSuggestion(),
            recentArtistsSuggestion(),
            recentAlbumsSuggestion(),
            favoritesSuggestion(),
            recommendedSongSuggestion(),
        ).filter {
            it.items.isNotEmpty()
        }

    override suspend fun topArtistsSuggestion(): Suggestion {
        val artists = smartRepository.topAlbumArtists().take(10)
        return Suggestion(ContentType.TopArtists, artists)
    }

    override suspend fun topAlbumsSuggestion(): Suggestion {
        val albums = smartRepository.topAlbums().take(10)
        return Suggestion(ContentType.TopAlbums, albums)
    }

    override suspend fun recentArtistsSuggestion(): Suggestion {
        val artists = smartRepository.recentAlbumArtists().take(10)
        return Suggestion(ContentType.RecentArtists, artists)
    }

    override suspend fun recentAlbumsSuggestion(): Suggestion {
        val albums = smartRepository.recentAlbums().take(10)
        return Suggestion(ContentType.RecentAlbums, albums)
    }

    override suspend fun favoritesSuggestion(): Suggestion {
        val songs = favoriteSongs()
        return Suggestion(ContentType.Favorites, songs.take(10))
    }

    override suspend fun recommendedSongSuggestion(): Suggestion {
        val songs = smartRepository.notRecentlyPlayedSongs().take(10)
        return Suggestion(ContentType.NotRecentlyPlayed, songs)
    }

    override suspend fun recentSongs(): List<Song> = smartRepository.recentSongs()

    override suspend fun topArtists(): List<Artist> = smartRepository.topAlbumArtists()

    override suspend fun recentArtists(): List<Artist> = smartRepository.recentAlbumArtists()

    override suspend fun topAlbums(): List<Album> = smartRepository.topAlbums()

    override suspend fun recentAlbums(): List<Album> = smartRepository.recentAlbums()

    override suspend fun playCountSongs(): List<Song> = smartRepository.playCountSongs()

    override fun playCountSongsFlow(): Flow<List<Song>> = smartRepository.playCountSongsFlow()

    override fun playCountSongsFlow(period: ListeningPeriod): Flow<List<Song>> = smartRepository.playCountSongsFlow(period)

    override suspend fun playCountSongs(period: ListeningPeriod): List<Song> = smartRepository.playCountSongs(period)

    override suspend fun songPlayStats(period: ListeningPeriod): List<SongPlayStat> = smartRepository.songPlayStats(period)

    override suspend fun songPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<SongPlayStat> = smartRepository.songPlayStats(startMillis, endMillis)

    override suspend fun artistPlayStats(period: ListeningPeriod): List<ArtistPlayStat> = smartRepository.artistPlayStats(period)

    override suspend fun artistPlayStats(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistPlayStat> = smartRepository.artistPlayStats(startMillis, endMillis)

    override fun artistPlayStatsFlow(period: ListeningPeriod): Flow<List<ArtistPlayStat>> = smartRepository.artistPlayStatsFlow(period)

    override suspend fun findSongsInPlayCount(songs: List<Song>): List<PlayCountEntity> = smartRepository.findSongsInPlayCount(songs)

    override suspend fun findSongInPlayCount(songId: Long): PlayCountEntity? = smartRepository.findSongInPlayCount(songId)

    override suspend fun insertOrIncrementPlayCount(
        song: Song,
        timePlayed: Long,
    ) = smartRepository.insetOrIncrementPlayCount(song, timePlayed)

    override suspend fun insertOrIncrementSkipCount(song: Song) = smartRepository.insetOrIncrementSkipCount(song)

    override suspend fun clearPlayCount() = smartRepository.clearPlayCount()

    override suspend fun upsertSongInHistory(currentSong: Song) = smartRepository.upsertSongInHistory(currentSong)

    override suspend fun deleteSongInHistory(songId: Long) = smartRepository.deleteSongInHistory(songId)

    override suspend fun deleteSongsInHistory(songIds: List<Long>) = smartRepository.deleteSongsInHistory(songIds)

    override suspend fun clearSongHistory() = smartRepository.clearSongHistory()

    override suspend fun historySongs(): List<Song> = smartRepository.historySongs()

    override fun historySongsFlow(): Flow<List<Song>> = smartRepository.historySongsFlow()

    override suspend fun notRecentlyPlayedSongs(): List<Song> = smartRepository.notRecentlyPlayedSongs()

    override suspend fun initializeBlacklist() {
        songRepository.initializeBlacklist()
    }

    override suspend fun search(
        query: SearchQuery,
        filter: SearchFilter?,
    ): List<Any> = searchRepository.searchAll(context, query, filter)

    override suspend fun searchSongs(query: String): List<Song> = songRepository.songs(query)

    override fun getLoginState(service: ScrobblingService): Flow<LoginState> = networkRepository.getLoginState(service)

    override suspend fun loginToService(
        service: ScrobblingService,
        params: LoginParams,
    ) = networkRepository.loginToService(service, params)

    override suspend fun logoutFromService(service: ScrobblingService) = networkRepository.logoutFromService(service)

    override suspend fun scrobble(
        service: ScrobblingService,
        song: Song,
        timestamp: Long,
    ): ScrobblingResult = networkRepository.scrobble(service, song, timestamp)

    override suspend fun updateNowPlaying(
        service: ScrobblingService,
        song: Song,
    ): ScrobblingResult = networkRepository.updateNowPlaying(service, song)

    override suspend fun deezerTrack(
        artist: String,
        title: String,
    ) = networkRepository.deezerTrack(artist, title)

    override suspend fun deezerArtist(
        name: String,
        limit: Int,
        index: Int,
    ) = networkRepository.deezerArtist(name, limit, index)

    override suspend fun deezerAlbum(
        artist: String,
        name: String,
    ) = networkRepository.deezerAlbum(artist, name)

    override suspend fun musicBrainzRecording(
        title: String,
        artist: String,
    ) = networkRepository.musicBrainzRecording(title, artist)

    override suspend fun musicBrainzRecordingDetails(id: String) = networkRepository.musicBrainzRecordingDetails(id)

    override suspend fun artistInfo(
        name: String,
        lang: String?,
        cache: String?,
    ) = networkRepository.artistInfo(name, lang, cache)

    override suspend fun albumInfo(
        artist: String,
        album: String,
        lang: String?,
    ) = networkRepository.albumInfo(artist, album, lang)
}
