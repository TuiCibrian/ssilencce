/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.R
import com.ssilencce.coil.CoverProvider
import com.ssilencce.coil.CustomArtistImageManager
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.TagSplitSettings
import com.ssilencce.core.model.profile.AchievementCatalog
import com.ssilencce.core.model.profile.AchievementMetrics
import com.ssilencce.core.model.profile.AchievementStatus
import com.ssilencce.core.model.profile.RecapPeriod
import com.ssilencce.core.model.profile.range
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.local.profile.ListeningInsightsStore
import com.ssilencce.data.local.profile.ProfileArtistAggregate
import com.ssilencce.data.local.profile.ProfileArtistPlay
import com.ssilencce.data.local.profile.ProfileArtistResolver
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.room.ArtistFirstPlay
import com.ssilencce.data.local.room.PlayCountDao
import com.ssilencce.data.local.room.PlayEventDao
import com.ssilencce.data.model.FavoriteLyricLine
import com.ssilencce.data.model.ListeningPeriod
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.SongPlayStat
import com.ssilencce.data.model.UserProfile
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

class ProfileViewModel(
    private val context: Context,
    private val repository: Repository,
    private val userProfileStore: UserProfileStore,
    private val playCountDao: PlayCountDao,
    private val playEventDao: PlayEventDao,
    private val insightsStore: ListeningInsightsStore,
    private val customArtistImageManager: CustomArtistImageManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val _recapHub = MutableStateFlow(ProfileRecapHubUiState())
    val recapHub = _recapHub.asStateFlow()

    private val _activeRecap = MutableStateFlow<ProfileRecapReaderState?>(null)
    val activeRecap = _activeRecap.asStateFlow()

    private val topListsCache = mutableMapOf<ListeningPeriod, ProfileTopLists>()
    private val recapCache = mutableMapOf<String, ProfileRecap>()
    private var topListsJob: Job? = null
    private var baseJob: Job? = null
    private var recapHubJob: Job? = null
    private var recapJob: Job? = null
    private var hasLoadedOnce = false

    /**
     * Reloads the whole screen. Called when the screen is shown so returning from the customize
     * screen, the lyrics or the edit sheet always reflects the current preferences and statistics.
     * All queries and derivations run on the IO dispatcher; the profile is the only trigger.
     */
    fun reload() {
        baseJob?.cancel()
        recapCache.clear()
        baseJob =
            viewModelScope.launch {
                _state.update { it.copy(loading = !hasLoadedOnce) }
                val snapshot = runIo { loadSnapshot() }.getOrNull()
                if (snapshot == null) {
                    _state.update { it.copy(loading = false) }
                    return@launch
                }
                val headerTint =
                    if (Preferences.profileHeaderTint) {
                        runIo { loadHeaderTint(snapshot.favorites.topSong?.song) }.getOrNull()
                    } else {
                        null
                    }
                topListsCache.clear()
                recapCache[snapshot.recap.period.key] = snapshot.recap
                hasLoadedOnce = true
                val imageRevision = customArtistImageManager.revision
                _state.update {
                    it.copy(
                        loading = false,
                        profile = snapshot.profile,
                        stats = snapshot.stats,
                        favorites = snapshot.favorites,
                        sections = Preferences.profileSections.visibleSections(),
                        headerTint = headerTint,
                        artistImageRevision = imageRevision,
                        favoriteLyrics = snapshot.favoriteLyrics,
                        achievements = snapshot.achievements,
                        heatmap = snapshot.heatmap,
                        discoveries = snapshot.discoveries,
                        recap = snapshot.recap,
                    )
                }
                loadTopLists(_state.value.period)
            }
    }

    private suspend fun loadSnapshot(): ProfileSnapshot {
        val profile = userProfileStore.profile()
        val library = loadLibrary()
        val playedSongs = loadPlayedSongs(ListeningPeriod.AllTime, library)
        val artistPlacements = loadArtistPlacements(ListeningPeriod.AllTime, library)
        val favoriteLyrics = userProfileStore.favoriteLyrics()
        val artistFirstPlays = insightsStore.artistFirstPlays(library.resolver)
        val artistDiscoveries = artistFirstPlays.firstPlayByKey()
        val discoverySongs = insightsStore.songFirstPlayed(playedSongs.map { it.song.id })
        val achievements =
            insightsStore.achievements(
                hasFavoriteLyric = profile.hasFavoriteLyric,
                artists = library.resolver,
                firstPlays = artistFirstPlays,
            )
        val lifetimeAchievements = AchievementCatalog.evaluate(achievements.lifetime)
        val heatmap =
            insightsStore.heatmap().map { cell ->
                ProfileHeatmapCell(weekday = cell.weekday, hour = cell.hour, playCount = cell.playCount)
            }
        val discoveries =
            artistFirstPlays
                .sortedWith(compareByDescending<ArtistFirstPlay> { it.firstPlayedAt }.thenBy { it.artistName })
                .take(DISCOVERY_LIMIT)
                .map { discovery ->
                    ProfileDiscovery(
                        artistName = discovery.artistName,
                        artist = library.resolver.artistForName(discovery.artistName),
                        firstPlayedAt = discovery.firstPlayedAt,
                    )
                }
        val baseFavorites = ProfileStatistics.favorites(playedSongs, artistPlacements, library.settings)
        val favorites =
            baseFavorites.copy(
                topSong = baseFavorites.topSong?.let { it.copy(firstPlayedAt = discoverySongs[it.song.id]) },
                topArtist = baseFavorites.topArtist?.let { it.copy(firstPlayedAt = artistDiscoveries.firstPlayedFor(it.name)) },
            )
        val recap =
            buildRecap(
                RecapPeriod.currentYear(),
                ZonedDateTime.now(),
                profile.hasFavoriteLyric,
                library,
                artistFirstPlays,
            )
        return ProfileSnapshot(
            profile = profile,
            stats =
                ProfileStats(
                    totalListeningTimeMs = playCountDao.totalListeningTime(),
                    currentStreakDays = ProfileStatistics.currentStreak(playEventDao.playedDays()),
                    librarySongCount = library.songs.size,
                ),
            favorites = favorites,
            favoriteLyrics = favoriteLyrics,
            achievements = lifetimeAchievements,
            heatmap = heatmap,
            discoveries = discoveries,
            recap = recap,
        )
    }

    private class ProfileLibrary(
        val songs: List<Song>,
        val songsById: Map<Long, Song>,
        val settings: TagSplitSettings,
        val resolver: ProfileArtistResolver,
    )

    private suspend fun loadLibrary(): ProfileLibrary {
        val songs = repository.allSongs()
        val settings = Preferences.tagSplitSettings
        return ProfileLibrary(
            songs = songs,
            songsById = songs.associateBy { it.id },
            settings = settings,
            resolver = ProfileArtistResolver(songs, settings, Preferences.useAlbumArtistIfArtistMissing),
        )
    }

    private suspend fun loadPlayedSongs(
        period: ListeningPeriod,
        library: ProfileLibrary,
    ): List<ProfilePlayedSong> = toPlayedSongs(repository.songPlayStats(period), library)

    private suspend fun loadPlayedSongs(
        startMillis: Long,
        endMillis: Long,
        library: ProfileLibrary,
    ): List<ProfilePlayedSong> = toPlayedSongs(repository.songPlayStats(startMillis, endMillis), library)

    private fun toPlayedSongs(
        stats: List<SongPlayStat>,
        library: ProfileLibrary,
    ): List<ProfilePlayedSong> =
        stats.map { stat ->
            val current = library.songsById[stat.song.id]
            val song = current ?: stat.song
            val artistName =
                if (current != null) {
                    library.resolver.displayCurrentArtist(current)
                } else {
                    library.resolver.displayLegacyArtist(stat.song.artistName, stat.song.albumArtistName)
                }
            ProfilePlayedSong(song = song, artistName = artistName, playCount = stat.playCount)
        }

    private suspend fun loadArtistPlacements(
        period: ListeningPeriod,
        library: ProfileLibrary,
    ): List<ProfileArtistAggregate> {
        if (period != ListeningPeriod.AllTime) {
            val cutoff = period.cutoffMillis()
            if (cutoff != null) {
                val rows =
                    playEventDao.songArtistPlayCountsSince(cutoff).map { count ->
                        ProfileArtistPlay(count.songId, count.artistName, count.playCount)
                    }
                return library.resolver.aggregateArtistPlays(rows)
            }
        }
        val rows =
            playCountDao.artistPlayCountRows().map { count ->
                ProfileArtistPlay(count.songId, count.artistName, count.playCount)
            }
        return library.resolver.aggregateArtistPlays(rows)
    }

    private suspend fun loadArtistPlacements(
        startMillis: Long,
        endMillis: Long,
        library: ProfileLibrary,
    ): List<ProfileArtistAggregate> {
        val rows =
            playEventDao.songArtistPlayCountsBetween(startMillis, endMillis).map { count ->
                ProfileArtistPlay(count.songId, count.artistName, count.playCount)
            }
        return library.resolver.aggregateArtistPlays(rows)
    }

    private fun List<ArtistFirstPlay>.firstPlayByKey(): Map<String, Long> {
        val result = HashMap<String, Long>(size)
        for (firstPlay in this) {
            val key = TagSplitPolicy.key(firstPlay.artistName) ?: continue
            result[key] = firstPlay.firstPlayedAt
        }
        return result
    }

    private fun Map<String, Long>.firstPlayedFor(artistName: String): Long? = this[TagSplitPolicy.key(artistName)]

    /**
     * Builds one month/year recap from the play-event tables. The repository only returns the
     * most-played rows; ranking and achievement evaluation use the same pure helpers as the
     * profile. Called on IO from the profile, the hub and the story reader.
     */
    private suspend fun buildRecap(
        period: RecapPeriod,
        now: ZonedDateTime,
        hasFavoriteLyric: Boolean,
        library: ProfileLibrary,
        allArtistFirstPlays: List<ArtistFirstPlay>,
    ): ProfileRecap {
        val range = period.range(now)
        val overview =
            insightsStore.periodOverview(
                range.startMillis,
                range.endMillis,
                library.resolver,
                allArtistFirstPlays,
            )
        val playedSongs = loadPlayedSongs(range.startMillis, range.endMillis, library)
        val artistPlacements = loadArtistPlacements(range.startMillis, range.endMillis, library)
        val rankedSongs = ProfileStatistics.rankedSongs(playedSongs, RECAP_TOP_LIMIT)
        val rankedArtists = ProfileStatistics.rankedArtists(artistPlacements, RECAP_TOP_LIMIT)
        val rankedAlbums = ProfileStatistics.rankedAlbums(playedSongs, RECAP_TOP_LIMIT)
        val songDiscoveries = insightsStore.songFirstPlayed(rankedSongs.map { it.song.id })
        val artistDiscoveries = allArtistFirstPlays.firstPlayByKey()
        val discoveries =
            overview.discoveredArtists.take(DISCOVERY_LIMIT).map { discovery ->
                ProfileDiscovery(
                    artistName = discovery.artistName,
                    artist = library.resolver.artistForName(discovery.artistName),
                    firstPlayedAt = discovery.firstPlayedAt,
                )
            }
        val firstNewArtist = overview.discoveredArtists.firstOrNull()
        val metrics =
            AchievementMetrics(
                longestStreakDays = ListeningInsightsStore.longestStreak(overview.playedDays),
                listeningTimeMs = overview.listeningTimeMs,
                distinctSongs = overview.distinctSongs,
                distinctArtists = overview.discoveredArtists.size,
                hasFavoriteLyric = hasFavoriteLyric,
            )
        val achievements = AchievementCatalog.evaluate(metrics)
        return ProfileRecap(
            period = period,
            hasData = overview.playCount > 0L,
            listeningTimeMs = overview.listeningTimeMs,
            playCount = overview.playCount,
            topSongs = rankedSongs.map { it.copy(firstPlayedAt = songDiscoveries[it.song.id]) },
            topArtists = rankedArtists.map { it.copy(firstPlayedAt = artistDiscoveries.firstPlayedFor(it.name)) },
            topAlbums = rankedAlbums,
            discoveries = discoveries,
            newArtists = overview.discoveredArtists.size,
            firstNewArtist = firstNewArtist?.artistName,
            firstNewArtistDate = firstNewArtist?.firstPlayedAt,
            peakHour = overview.peak?.hour,
            peakWeekday = overview.peak?.weekday,
            streakDays = metrics.longestStreakDays,
            earnedAchievements = achievements.filter { it.earned },
            totalAchievements = achievements.size,
        )
    }

    /** Featured previous month/year and the browsable past months/years of the recap hub. */
    private suspend fun buildRecapHub(): ProfileRecapHub {
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        val previousMonth = RecapPeriod.previousMonth(today)
        val currentYear = RecapPeriod.currentYear(today)
        val previousRange = previousMonth.range(now)
        val yearRange = currentYear.range(now)
        val library = loadLibrary()
        val artistFirstPlays = insightsStore.artistFirstPlays(library.resolver)
        val previousOverview =
            insightsStore.periodOverview(
                previousRange.startMillis,
                previousRange.endMillis,
                library.resolver,
                artistFirstPlays,
            )
        val yearOverview =
            insightsStore.periodOverview(
                yearRange.startMillis,
                yearRange.endMillis,
                library.resolver,
                artistFirstPlays,
            )
        val playedMonths = insightsStore.playedMonths()
        val pastMonths =
            playedMonths
                .map { month -> RecapPeriod.month(month.year, month.month) to month.playCount }
                .filter { (period, _) -> period.sortKey < previousMonth.sortKey }
                .map { (period, plays) ->
                    ProfileRecapSummary(period = period, hasData = plays > 0L, playCount = plays)
                }
        val pastYears =
            playedMonths
                .groupBy { it.year }
                .filterKeys { it < currentYear.year }
                .map { (year, months) ->
                    ProfileRecapSummary(
                        period = RecapPeriod.year(year),
                        hasData = true,
                        playCount = months.sumOf { it.playCount },
                    )
                }.sortedByDescending { it.period.year }
        return ProfileRecapHub(
            previousMonth =
                ProfileRecapSummary(
                    period = previousMonth,
                    hasData = previousOverview.playCount > 0L,
                    listeningTimeMs = previousOverview.listeningTimeMs,
                    playCount = previousOverview.playCount,
                ),
            year =
                ProfileRecapSummary(
                    period = currentYear,
                    hasData = yearOverview.playCount > 0L,
                    listeningTimeMs = yearOverview.listeningTimeMs,
                    playCount = yearOverview.playCount,
                ),
            pastMonths = pastMonths,
            pastYears = pastYears,
        )
    }

    /** Recomputes the hub while it is visible; cancelled when the hub closes. */
    fun loadRecapHub() {
        recapHubJob?.cancel()
        _recapHub.value = ProfileRecapHubUiState(loading = true, hub = _recapHub.value.hub)
        recapHubJob =
            viewModelScope.launch {
                val hub = runIo { buildRecapHub() }.getOrNull()
                _recapHub.value = ProfileRecapHubUiState(loading = false, hub = hub ?: _recapHub.value.hub)
            }
    }

    fun closeRecapHub() {
        recapHubJob?.cancel()
        _recapHub.value = ProfileRecapHubUiState()
    }

    /** Opens the story for [period]; a cached recap is shown immediately while it refreshes. */
    fun openRecap(period: RecapPeriod) {
        val cached = recapCache[period.key]
        _activeRecap.value = ProfileRecapReaderState(period = period, loading = cached == null, recap = cached)
        recapJob?.cancel()
        recapJob =
            viewModelScope.launch {
                val recap =
                    runIo {
                        val library = loadLibrary()
                        val firstPlays = insightsStore.artistFirstPlays(library.resolver)
                        buildRecap(
                            period,
                            ZonedDateTime.now(),
                            _state.value.profile.hasFavoriteLyric,
                            library,
                            firstPlays,
                        )
                    }.getOrNull()
                if (recap != null) recapCache[period.key] = recap
                if (_activeRecap.value?.period == period) {
                    _activeRecap.value =
                        ProfileRecapReaderState(period = period, loading = false, recap = recap)
                }
            }
    }

    fun closeRecap() {
        recapJob?.cancel()
        _activeRecap.value = null
    }

    /**
     * Decodes the top song's artwork and extracts its readable palette background. Palette
     * extraction is CPU-bound and only runs when the header tint option is enabled.
     */
    private suspend fun loadHeaderTint(song: Song?): Int? {
        if (song == null) return null
        val uri = CoverProvider.getImageUri(CoverProvider.SONG_COVER_PATH, song.id, TINT_COVER_SIZE) ?: return null
        val bitmap = decodeBitmap(uri) ?: return null
        return try {
            PaletteProcessor.getPaletteColor(context, bitmap).backgroundColor
        } catch (error: Exception) {
            Log.e(TAG, "Could not extract the profile header color", error)
            null
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private suspend fun decodeBitmap(uri: Uri): Bitmap? =
        try {
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Could not decode the profile header artwork", error)
            null
        }

    fun selectPeriod(period: ListeningPeriod) {
        if (period == ListeningPeriod.Last12Months) return
        if (_state.value.period == period) return
        _state.update { it.copy(period = period) }
        loadTopLists(period)
    }

    fun saveProfile(
        username: String,
        bio: String,
        newAvatar: Uri?,
        removeAvatar: Boolean,
    ) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val identitySaved =
                runIo { userProfileStore.saveIdentity(username, bio) }
                    .onFailure { Log.e(TAG, "Could not save the profile identity", it) }
                    .getOrDefault(false)
            val avatarSaved =
                when {
                    newAvatar != null -> {
                        runIo { userProfileStore.saveAvatar(newAvatar) }
                            .onFailure { Log.e(TAG, "Could not save the profile photo", it) }
                            .getOrDefault(false)
                    }

                    removeAvatar -> {
                        runIo { userProfileStore.removeAvatar() }
                            .onFailure { Log.e(TAG, "Could not remove the profile photo", it) }
                            .getOrDefault(false)
                    }

                    else -> {
                        true
                    }
                }
            val profile = runIo { userProfileStore.profile() }.getOrNull()
            _state.update { it.copy(saving = false, profile = profile ?: it.profile) }
            val message =
                when {
                    identitySaved && avatarSaved -> R.string.profile_saved
                    identitySaved -> R.string.profile_photo_save_failed
                    avatarSaved -> R.string.profile_identity_save_failed
                    else -> R.string.profile_save_failed
                }
            Log.d(TAG, "Profile save finished (identity=$identitySaved, photo=$avatarSaved)")
            _messages.send(message)
        }
    }

    fun removeFavoriteLyric(line: String) {
        if (line.isBlank()) return
        viewModelScope.launch {
            val previous = _state.value.favoriteLyrics
            val removedLine = previous.firstOrNull { it.line == line }
            val lyrics =
                runIo { userProfileStore.removeFavoriteLyric(line) }
                    .onFailure { Log.e(TAG, "Could not remove the favorite lyric line", it) }
                    .getOrDefault(previous)
            val profile = runIo { userProfileStore.profile() }.getOrNull()
            _state.update { it.copy(profile = profile ?: it.profile, favoriteLyrics = lyrics) }
            val removed = previous.any { it.line == line } && lyrics.none { it.line == line }
            if (removed && removedLine != null) {
                AuroraFeedback.showAction(R.string.profile_favorite_lyric_cleared) {
                    restoreFavoriteLyric(removedLine)
                }
            } else {
                _messages.send(if (removed) R.string.profile_favorite_lyric_cleared else R.string.profile_save_failed)
            }
        }
    }

    private fun restoreFavoriteLyric(line: FavoriteLyricLine) {
        viewModelScope.launch {
            runIo { userProfileStore.saveFavoriteLyric(line.line, line.title, line.artist) }
            val lyrics = runIo { userProfileStore.favoriteLyrics() }.getOrDefault(_state.value.favoriteLyrics)
            val profile = runIo { userProfileStore.profile() }.getOrNull()
            _state.update { it.copy(profile = profile ?: it.profile, favoriteLyrics = lyrics) }
        }
    }

    fun moveFavoriteLyric(
        fromIndex: Int,
        toIndex: Int,
    ) {
        viewModelScope.launch {
            val lyrics =
                runIo { userProfileStore.moveFavoriteLyric(fromIndex, toIndex) }
                    .onFailure { Log.e(TAG, "Could not reorder the favorite lyric lines", it) }
                    .getOrDefault(_state.value.favoriteLyrics)
            val profile = runIo { userProfileStore.profile() }.getOrNull()
            _state.update { it.copy(profile = profile ?: it.profile, favoriteLyrics = lyrics) }
        }
    }

    private fun loadTopLists(period: ListeningPeriod) {
        topListsCache[period]?.let { cached ->
            _state.update { it.copy(topLists = cached, topLoading = false) }
            return
        }
        topListsJob?.cancel()
        _state.update { it.copy(topLoading = true) }
        topListsJob =
            viewModelScope.launch {
                val lists =
                    runIo {
                        val library = loadLibrary()
                        val playedSongs = loadPlayedSongs(period, library)
                        val artistPlacements = loadArtistPlacements(period, library)
                        val rankedSongs = ProfileStatistics.rankedSongs(playedSongs, TOP_LIST_LIMIT)
                        val rankedArtists = ProfileStatistics.rankedArtists(artistPlacements, TOP_LIST_LIMIT)
                        val songDiscoveries = insightsStore.songFirstPlayed(rankedSongs.map { it.song.id })
                        val artistDiscoveries = insightsStore.artistFirstPlays(library.resolver).firstPlayByKey()
                        ProfileTopLists(
                            songs = rankedSongs.map { it.copy(firstPlayedAt = songDiscoveries[it.song.id]) },
                            artists = rankedArtists.map { it.copy(firstPlayedAt = artistDiscoveries.firstPlayedFor(it.name)) },
                            albums = ProfileStatistics.rankedAlbums(playedSongs, TOP_LIST_LIMIT),
                        )
                    }.getOrDefault(ProfileTopLists())
                topListsCache[period] = lists
                _state.update {
                    if (it.period == period) {
                        it.copy(topLists = lists, topLoading = false)
                    } else {
                        it
                    }
                }
            }
    }

    private data class ProfileSnapshot(
        val profile: UserProfile,
        val stats: ProfileStats,
        val favorites: ProfileFavorites,
        val favoriteLyrics: List<FavoriteLyricLine>,
        val achievements: List<AchievementStatus>,
        val heatmap: List<ProfileHeatmapCell>,
        val discoveries: List<ProfileDiscovery>,
        val recap: ProfileRecap,
    )

    private suspend fun <T> runIo(block: suspend () -> T): Result<T> =
        try {
            Result.success(withContext(Dispatchers.IO) { block() })
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }

    companion object {
        private const val TAG = "ProfileViewModel"
        private const val TOP_LIST_LIMIT = 5
        private const val RECAP_TOP_LIMIT = 5
        private const val TINT_COVER_SIZE = 480
        private const val DISCOVERY_LIMIT = 5
    }
}
