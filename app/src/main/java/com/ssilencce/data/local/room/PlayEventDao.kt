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

package com.ssilencce.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.ssilencce.data.model.Song
import kotlinx.coroutines.flow.Flow

data class SongPlayCount(
    val songId: Long,
    val playCount: Long,
)

data class ArtistIdPlayCount(
    val artistId: Long,
    val artistName: String,
    val playCount: Long,
    val totalPlayCount: Long,
)

data class ArtistEventPlayCount(
    val artistName: String,
    val playCount: Long,
    val totalPlayCount: Long,
)

/** Plays of one local-time weekday (SQLite `%w`, 0 = Sunday) and hour (`%H`). */
data class HourWeekdayPlayCount(
    val weekday: Int,
    val hour: Int,
    val playCount: Long,
)

/** First recorded play of an artist, used for discovery dates. */
data class ArtistFirstPlay(
    val artistName: String,
    val firstPlayedAt: Long,
)

/** First recorded play of a song, used for discovery dates. */
data class SongFirstPlay(
    val songId: Long,
    val firstPlayedAt: Long,
)

/** Plays of one song with the artist string recorded on those events. */
data class ArtistEventSongPlayCount(
    val songId: Long,
    val artistName: String,
    val playCount: Long,
)

/** First recorded play of one song with the artist string recorded on its events. */
data class ArtistFirstPlayBySong(
    val songId: Long,
    val artistName: String,
    val firstPlayedAt: Long,
)

/** Plays recorded in one local calendar month, used to browse past recaps. */
data class PlayedMonth(
    val year: Int,
    val month: Int,
    val playCount: Long,
)

@Dao
interface PlayEventDao {
    @Insert
    suspend fun insert(event: PlayEventEntity)

    /**
     * Commits the aggregate increment and its play event in one Room transaction. Period
     * statistics therefore never count a play that the aggregate table did not record.
     */
    @Transaction
    suspend fun recordPlay(
        song: Song,
        timePlayed: Long,
        playCountDao: PlayCountDao,
    ) {
        playCountDao.insertOrIncrementPlayCount(song, timePlayed)
        insert(
            PlayEventEntity(
                songId = song.id,
                artistName = song.artistName,
                playedAt = timePlayed,
            ),
        )
    }

    @Query("SELECT COUNT(*) FROM PlayEventEntity WHERE played_at >= :cutoff")
    suspend fun playCountSince(cutoff: Long): Long

    @Query("SELECT COUNT(*) FROM PlayEventEntity WHERE played_at >= :startMillis AND played_at < :endMillis")
    suspend fun playCountBetween(
        startMillis: Long,
        endMillis: Long,
    ): Long

    /**
     * Listening time of the events in the range: every event contributes the full duration of its
     * song from the aggregate table. Events whose song is no longer in the play counts are ignored.
     */
    @Query(
        """
        SELECT COALESCE(SUM(p.duration), 0)
        FROM PlayEventEntity e
        INNER JOIN PlayCountEntity p ON p.id = e.song_id
        WHERE e.played_at >= :startMillis AND e.played_at < :endMillis
        """,
    )
    suspend fun listeningTimeBetween(
        startMillis: Long,
        endMillis: Long,
    ): Long

    @Query("SELECT COUNT(DISTINCT song_id) FROM PlayEventEntity")
    suspend fun distinctSongCount(): Int

    @Query(
        """
        SELECT COUNT(DISTINCT song_id)
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        """,
    )
    suspend fun distinctSongCountBetween(
        startMillis: Long,
        endMillis: Long,
    ): Int

    @Query("SELECT COUNT(DISTINCT artist_name) FROM PlayEventEntity")
    suspend fun distinctArtistCount(): Int

    /** Raw distinct recorded artist names, for split-aware distinct counting in Kotlin. */
    @Query("SELECT DISTINCT artist_name FROM PlayEventEntity")
    suspend fun distinctArtistNames(): List<String>

    /** First recorded play per raw artist name, for split-aware discovery dates in Kotlin. */
    @Query(
        """
        SELECT artist_name AS artistName, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        GROUP BY artist_name
        """,
    )
    suspend fun allArtistFirstPlays(): List<ArtistFirstPlay>

    /** Plays grouped by local weekday and hour, for the When you listen heatmap. */
    @Query(
        """
        SELECT CAST(strftime('%w', played_at / 1000, 'unixepoch', 'localtime') AS INTEGER) AS weekday,
            CAST(strftime('%H', played_at / 1000, 'unixepoch', 'localtime') AS INTEGER) AS hour,
            COUNT(*) AS playCount
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        GROUP BY weekday, hour
        """,
    )
    suspend fun hourWeekdayPlays(
        startMillis: Long,
        endMillis: Long,
    ): List<HourWeekdayPlayCount>

    /** Artists ordered by their most recent discovery first. */
    @Query(
        """
        SELECT artist_name AS artistName, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        GROUP BY artist_name
        ORDER BY firstPlayedAt DESC
        LIMIT :limit
        """,
    )
    suspend fun recentArtistDiscoveries(limit: Int): List<ArtistFirstPlay>

    /** Artists whose first recorded play falls inside the range, earliest discovery first. */
    @Query(
        """
        SELECT artist_name AS artistName, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        GROUP BY artist_name
        HAVING MIN(played_at) >= :startMillis AND MIN(played_at) < :endMillis
        ORDER BY firstPlayedAt ASC
        """,
    )
    suspend fun artistsDiscoveredBetween(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistFirstPlay>

    @Query(
        """
        SELECT song_id AS songId, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        WHERE song_id IN (:songIds)
        GROUP BY song_id
        """,
    )
    suspend fun songFirstPlays(songIds: List<Long>): List<SongFirstPlay>

    @Query(
        """
        SELECT artist_name AS artistName, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        WHERE artist_name IN (:artistNames)
        GROUP BY artist_name
        """,
    )
    suspend fun artistFirstPlays(artistNames: List<String>): List<ArtistFirstPlay>

    /**
     * Per-song event counts split by the artist string recorded on each event, for profile
     * attribution through the current library song. Rows are grouped by song id, so the profile
     * can resolve current artists once per song and fall back to the recorded string only when
     * the song is gone.
     */
    @Query(
        """
        SELECT song_id AS songId, artist_name AS artistName, COUNT(*) AS playCount
        FROM PlayEventEntity
        WHERE played_at >= :cutoff
        GROUP BY song_id, artist_name
        """,
    )
    suspend fun songArtistPlayCountsSince(cutoff: Long): List<ArtistEventSongPlayCount>

    @Query(
        """
        SELECT song_id AS songId, artist_name AS artistName, COUNT(*) AS playCount
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        GROUP BY song_id, artist_name
        """,
    )
    suspend fun songArtistPlayCountsBetween(
        startMillis: Long,
        endMillis: Long,
    ): List<ArtistEventSongPlayCount>

    /**
     * First recorded play per song and recorded artist string; resolved by song id in Kotlin so
     * current library artists (not the stale recorded string) own the discovery date.
     */
    @Query(
        """
        SELECT song_id AS songId, artist_name AS artistName, MIN(played_at) AS firstPlayedAt
        FROM PlayEventEntity
        GROUP BY song_id, artist_name
        """,
    )
    suspend fun artistFirstPlaysBySong(): List<ArtistFirstPlayBySong>

    /** Distinct local calendar days with at least one recorded play inside the range. */
    @Query(
        """
        SELECT DISTINCT strftime('%Y-%m-%d', played_at / 1000, 'unixepoch', 'localtime') AS day
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        ORDER BY day DESC
        """,
    )
    suspend fun playedDaysBetween(
        startMillis: Long,
        endMillis: Long,
    ): List<String>

    /** Distinct local calendar days with at least one recorded play, newest first. */
    @Query(
        """
        SELECT DISTINCT strftime('%Y-%m-%d', played_at / 1000, 'unixepoch', 'localtime') AS day
        FROM PlayEventEntity
        ORDER BY day DESC
        """,
    )
    suspend fun playedDays(): List<String>

    @Query(
        """
        SELECT song_id AS songId, COUNT(*) AS playCount
        FROM PlayEventEntity
        WHERE played_at >= :cutoff
        GROUP BY song_id
        ORDER BY playCount DESC, MAX(played_at) DESC
        LIMIT :limit
        """,
    )
    suspend fun topSongsSince(
        cutoff: Long,
        limit: Int,
    ): List<SongPlayCount>

    @Query(
        """
        SELECT song_id AS songId, COUNT(*) AS playCount
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        GROUP BY song_id
        ORDER BY playCount DESC, MAX(played_at) DESC
        LIMIT :limit
        """,
    )
    suspend fun topSongsBetween(
        startMillis: Long,
        endMillis: Long,
        limit: Int,
    ): List<SongPlayCount>

    @Query(
        """
        SELECT p.*
        FROM PlayEventEntity e
        INNER JOIN PlayCountEntity p ON p.id = e.song_id
        WHERE e.played_at >= :cutoff
        GROUP BY p.id
        ORDER BY COUNT(*) DESC, MAX(e.played_at) DESC
        LIMIT :limit
        """,
    )
    fun topSongsSinceFlow(
        cutoff: Long,
        limit: Int,
    ): Flow<List<PlayCountEntity>>

    @Query(
        """
        SELECT artist_name AS artistName, COUNT(*) AS playCount,
            (SELECT COUNT(*) FROM PlayEventEntity WHERE played_at >= :cutoff) AS totalPlayCount
        FROM PlayEventEntity
        WHERE played_at >= :cutoff
        GROUP BY artist_name
        ORDER BY playCount DESC, artist_name ASC
        LIMIT :limit
        """,
    )
    suspend fun topArtistsSince(
        cutoff: Long,
        limit: Int,
    ): List<ArtistEventPlayCount>

    @Query(
        """
        SELECT artist_name AS artistName, COUNT(*) AS playCount,
            (SELECT COUNT(*) FROM PlayEventEntity WHERE played_at >= :startMillis AND played_at < :endMillis) AS totalPlayCount
        FROM PlayEventEntity
        WHERE played_at >= :startMillis AND played_at < :endMillis
        GROUP BY artist_name
        ORDER BY playCount DESC, artist_name ASC
        LIMIT :limit
        """,
    )
    suspend fun topArtistsBetween(
        startMillis: Long,
        endMillis: Long,
        limit: Int,
    ): List<ArtistEventPlayCount>

    @Query(
        """
        SELECT artist_name AS artistName, COUNT(*) AS playCount,
            (SELECT COUNT(*) FROM PlayEventEntity WHERE played_at >= :cutoff) AS totalPlayCount
        FROM PlayEventEntity
        WHERE played_at >= :cutoff
        GROUP BY artist_name
        ORDER BY playCount DESC, artist_name ASC
        LIMIT :limit
        """,
    )
    fun topArtistsSinceFlow(
        cutoff: Long,
        limit: Int,
    ): Flow<List<ArtistEventPlayCount>>

    /**
     * Local calendar months with at least one recorded play, newest first. Used only while the
     * recap hub is open to list the browsable past months.
     */
    @Query(
        """
        SELECT CAST(strftime('%Y', played_at / 1000, 'unixepoch', 'localtime') AS INTEGER) AS year,
            CAST(strftime('%m', played_at / 1000, 'unixepoch', 'localtime') AS INTEGER) AS month,
            COUNT(*) AS playCount
        FROM PlayEventEntity
        GROUP BY year, month
        ORDER BY year DESC, month DESC
        """,
    )
    suspend fun playedMonths(): List<PlayedMonth>

    @Query("DELETE FROM PlayEventEntity WHERE played_at < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)

    @Query("DELETE FROM PlayEventEntity WHERE song_id IN (:songIds)")
    suspend fun deleteSongsInPlayEvents(songIds: List<Long>)

    @Query("SELECT COUNT(*) FROM PlayEventEntity WHERE song_id IN (:songIds)")
    suspend fun countSongsInPlayEvents(songIds: List<Long>): Int

    @Query("DELETE FROM PlayEventEntity")
    suspend fun clear()
}
