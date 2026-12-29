package com.ssilencce.playback.shuffle

import android.os.Build
import android.util.Log
import com.ssilencce.core.model.shuffle.GroupShuffleMode
import com.ssilencce.core.model.shuffle.ShuffleGroupEntity
import com.ssilencce.core.model.shuffle.ShuffleGroupKeyPolicy
import com.ssilencce.core.model.shuffle.ShuffleModeAvailabilityPolicy
import com.ssilencce.core.model.shuffle.SpecialShuffleMode
import com.ssilencce.core.sort.ShuffleGroupSortPolicy
import com.ssilencce.data.SongProvider
import com.ssilencce.data.local.repository.AlbumGroupingPolicy
import com.ssilencce.data.local.repository.AlbumGroupingStrategy
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.ExpandedSong
import com.ssilencce.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.ln

class ShuffleManager : KoinComponent {
    private val repository: Repository by inject()

    suspend fun applySmartShuffle(
        songs: List<Song>,
        mode: SpecialShuffleMode,
    ): List<Song> {
        if (songs.isEmpty()) return emptyList()
        return smartShuffleOrder(songs, mode).map { songs[it] }
    }

    /**
     * New order for the current queue: [currentIndex] first, then every other index following
     * [mode]. The result is a permutation of [songs] indices; no song is added or dropped.
     */
    suspend fun orderActiveQueue(
        songs: List<Song>,
        currentIndex: Int,
        mode: SpecialShuffleMode,
    ): List<Int> {
        if (songs.isEmpty()) return emptyList()
        val current = currentIndex.coerceIn(songs.indices)
        val order = smartShuffleOrder(songs, mode)
        return ArrayList<Int>(order.size).apply {
            add(current)
            order.forEach { index ->
                if (index != current) add(index)
            }
        }
    }

    private suspend fun smartShuffleOrder(
        songs: List<Song>,
        mode: SpecialShuffleMode,
    ): List<Int> {
        if (songs.isEmpty()) return emptyList()

        // A stale persisted composer mode must not silently degrade to uniform weights below API 30.
        if (!ShuffleModeAvailabilityPolicy.isAvailable(mode.composerDependent, Build.VERSION.SDK_INT)) {
            return songs.indices.shuffled()
        }

        val expandedSongs = songs.expandSongsBatch()
        val now = System.currentTimeMillis()

        return try {
            when (mode) {
                SpecialShuffleMode.PureRandom -> {
                    expandedSongs.indices.shuffled()
                }

                SpecialShuffleMode.MostPlayed -> {
                    weightedShuffleIndices(expandedSongs) {
                        ln(it.playCount.toDouble() + 1.0) + 1.0
                    }
                }

                SpecialShuffleMode.MostPlayedArtists -> {
                    val artistWeights =
                        expandedSongs
                            .groupBy { it.albumArtistName ?: it.artistId }
                            .mapValues { entry ->
                                ln(entry.value.sumOf { s -> s.playCount }.toDouble() + 1.0)
                            }

                    weightedShuffleIndices(expandedSongs) { song ->
                        val key = song.albumArtistName ?: song.artistId
                        1.0 + (artistWeights[key] ?: 0.0)
                    }
                }

                SpecialShuffleMode.MostPlayedAlbums -> {
                    val strategy = AlbumGroupingStrategy.current()
                    val albumWeights =
                        expandedSongs
                            .groupBy { AlbumGroupingPolicy.groupKey(it, strategy) }
                            .mapValues { entry ->
                                ln(entry.value.sumOf { s -> s.playCount }.toDouble() + 1.0)
                            }

                    weightedShuffleIndices(expandedSongs) { song ->
                        1.0 + (albumWeights[AlbumGroupingPolicy.groupKey(song, strategy)] ?: 0.0)
                    }
                }

                SpecialShuffleMode.MostPlayedAlbumArtists -> {
                    val albumArtistWeights =
                        expandedSongs
                            .groupBy { ShuffleGroupKeyPolicy.albumArtist(it) }
                            .mapValues { entry ->
                                ln(entry.value.sumOf { s -> s.playCount }.toDouble() + 1.0)
                            }

                    weightedShuffleIndices(expandedSongs) { song ->
                        val key = ShuffleGroupKeyPolicy.albumArtist(song)
                        1.0 + (albumArtistWeights[key] ?: 0.0)
                    }
                }

                SpecialShuffleMode.MostPlayedComposers -> {
                    val composerWeights =
                        expandedSongs
                            .groupBy { ShuffleGroupKeyPolicy.composer(it) }
                            .mapValues { entry ->
                                ln(entry.value.sumOf { s -> s.playCount }.toDouble() + 1.0)
                            }

                    weightedShuffleIndices(expandedSongs) { song ->
                        val key = ShuffleGroupKeyPolicy.composer(song)
                        1.0 + (composerWeights[key] ?: 0.0)
                    }
                }

                SpecialShuffleMode.FavoriteSongs -> {
                    weightedShuffleIndices(expandedSongs) { song ->
                        if (song.isFavorite) 6.0 else 1.0
                    }
                }

                SpecialShuffleMode.ForgottenSongs -> {
                    weightedShuffleIndices(expandedSongs) { song ->
                        val days = ((now - song.lastPlayedAt).coerceAtLeast(0L)) / MILLIS_IN_DAY
                        ln(days + 1.0).coerceAtLeast(0.1)
                    }
                }

                SpecialShuffleMode.RecentlyAdded -> {
                    weightedShuffleIndices(expandedSongs) { song ->
                        val daysOld = ((now - song.dateAdded).coerceAtLeast(0L)) / MILLIS_IN_DAY
                        val weight = 10.0 / (daysOld + 1.0)
                        weight.coerceAtLeast(0.1)
                    }
                }

                SpecialShuffleMode.Combined -> {
                    val maxPlayCount = expandedSongs.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1
                    val maxDaysSincePlayed =
                        expandedSongs.maxOfOrNull { now - it.lastPlayedAt }?.coerceAtLeast(1L) ?: 1L
                    val maxAge = expandedSongs.maxOfOrNull { now - it.dateAdded }?.coerceAtLeast(1L) ?: 1L

                    weightedShuffleIndices(expandedSongs) { song ->
                        combinedWeight(song, now, maxPlayCount, maxDaysSincePlayed, maxAge)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ShuffleManager", "smartShuffleOrder() failed in mode: $mode", e)
            expandedSongs.indices.shuffled()
        }
    }

    private fun combinedWeight(
        song: ExpandedSong,
        now: Long,
        maxPlayCount: Int,
        maxDaysSincePlayed: Long,
        maxAge: Long,
    ): Double {
        val playCountScore = song.playCount.toDouble() / maxPlayCount.toDouble()

        val daysSincePlayed = (now - song.lastPlayedAt).coerceAtLeast(0L)
        val forgottenScore = daysSincePlayed.toDouble() / maxDaysSincePlayed.toDouble()

        val age = (now - song.dateAdded).coerceAtLeast(0L)
        val recencyScore = 1.0 - (age.toDouble() / maxAge.toDouble())

        val favMultiplier = if (song.isFavorite) FAVORITE_MULTIPLIER else 1.0
        val finalWeight =
            (
                (WEIGHT_PLAY_COUNT * playCountScore) +
                    (WEIGHT_FORGOTTENNESS * forgottenScore) +
                    (WEIGHT_RECENCY * recencyScore)
            ) * favMultiplier

        return finalWeight.coerceAtLeast(0.01)
    }

    private suspend fun List<Song>.expandSongsBatch(): List<ExpandedSong> {
        val playCountsMap = repository.findSongsInPlayCount(this).associateBy { it.id }
        val favorites = repository.findSongsInFavorites(this).map { it.id }.toSet()
        return this.map { song ->
            val stats = playCountsMap[song.id]
            ExpandedSong(
                song = song,
                playCount = stats?.playCount ?: 0,
                skipCount = stats?.skipCount ?: 0,
                lastPlayedAt = stats?.timePlayed ?: 0L,
                isFavorite = favorites.contains(song.id),
            )
        }
    }

    private fun <T> weightedShuffleIndices(
        items: List<T>,
        weightFunc: (T) -> Double,
    ): List<Int> {
        if (items.isEmpty()) return emptyList()

        val rng = java.util.Random(System.nanoTime())

        return items.indices
            .map { index ->
                val weight = weightFunc(items[index])
                val safeWeight = if (weight.isFinite() && weight > 0) weight else 1.0

                val r = rng.nextDouble()
                val score = ln(r) / safeWeight

                index to score
            }.sortedByDescending { it.second }
            .map { it.first }
    }

    suspend fun <T : SongProvider> shuffleByProvider(
        providers: List<T>?,
        mode: GroupShuffleMode,
        entity: ShuffleGroupEntity,
    ): List<Song> =
        withContext(Dispatchers.IO) {
            if (providers.isNullOrEmpty()) {
                emptyList()
            } else {
                val mutableProviders = providers.toMutableList()
                when (mode) {
                    GroupShuffleMode.ByGroup -> {
                        val sortMode = ShuffleGroupSortPolicy.sortMode(entity)
                        mutableProviders.shuffle()
                        mutableProviders.flatMap { group ->
                            with(sortMode) { group.songs.sorted() }
                        }
                    }

                    GroupShuffleMode.BySong -> {
                        mutableProviders.flatMap { it.songs.shuffled() }
                    }

                    GroupShuffleMode.FullRandom -> {
                        mutableProviders.shuffle()
                        mutableProviders.flatMap { it.songs.shuffled() }
                    }
                }
            }
        }

    companion object {
        private const val MILLIS_IN_DAY = 86400000.0
        private const val WEIGHT_PLAY_COUNT = 0.4
        private const val WEIGHT_FORGOTTENNESS = 0.3
        private const val WEIGHT_RECENCY = 0.3
        private const val FAVORITE_MULTIPLIER = 1.2
    }
}
