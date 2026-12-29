/*
 * Copyright (c) 2020 Hemanth Savarla.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 */
package com.ssilencce.data.local.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.ssilencce.data.mapper.toPlayCount
import com.ssilencce.data.model.Song
import kotlinx.coroutines.flow.Flow

/** All-time plays of one song with the artist snapshot stored when it was first played. */
data class ArtistPlayCountRow(
    val songId: Long,
    val artistName: String,
    val playCount: Long,
)

@Dao
interface PlayCountDao {
    companion object {
        private const val PLAY_COUNT_LIMIT = 100
    }

    @Upsert
    suspend fun upsertSongInPlayCount(playCountEntity: PlayCountEntity)

    @Upsert
    suspend fun upsertSongsInPlayCount(playCountEntities: List<PlayCountEntity>)

    @Query("SELECT * FROM PlayCountEntity")
    suspend fun allPlayCounts(): List<PlayCountEntity>

    @Query("SELECT id, play_count AS playCount, time_played AS timePlayed FROM PlayCountEntity")
    suspend fun allPlayStatistics(): List<SongPlayStatistics>

    /** Per-song play counts with the stored artist snapshot, for current-song attribution. */
    @Query("SELECT id AS songId, artist_name AS artistName, play_count AS playCount FROM PlayCountEntity WHERE play_count > 0")
    suspend fun artistPlayCountRows(): List<ArtistPlayCountRow>

    /** Approximate time spent listening: full duration for every recorded play. */
    @Query("SELECT COALESCE(SUM(duration * play_count), 0) FROM PlayCountEntity WHERE play_count > 0")
    suspend fun totalListeningTime(): Long

    @Query("DELETE FROM PlayCountEntity WHERE id = :songId")
    suspend fun deleteSongInPlayCount(songId: Long)

    @Query("DELETE FROM PlayCountEntity WHERE id IN(:songIds)")
    suspend fun deleteSongsInPlayCount(songIds: List<Long>)

    @Query("SELECT * FROM PlayCountEntity WHERE id IN (:songIds)")
    suspend fun findSongsExistInPlayCount(songIds: List<Long>): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE id =:songId LIMIT 1")
    suspend fun findSongExistInPlayCount(songId: Long): PlayCountEntity?

    @Transaction
    suspend fun insertOrIncrementPlayCount(
        song: Song,
        timePlayed: Long,
    ) {
        val playCountEntity =
            findSongExistInPlayCount(song.id)
                ?: song.toPlayCount(timePlayed = timePlayed)

        upsertSongInPlayCount(
            playCountEntity.copy(
                playCount = playCountEntity.playCount + 1,
                timePlayed = timePlayed,
            ),
        )
    }

    @Transaction
    suspend fun insertOrIncrementSkipCount(song: Song) {
        val playCountEntity =
            findSongExistInPlayCount(song.id)
                ?: song.toPlayCount()

        upsertSongInPlayCount(playCountEntity.copy(skipCount = playCountEntity.skipCount + 1))
    }

    @Query("SELECT * FROM PlayCountEntity WHERE play_count > 0 ORDER BY play_count DESC LIMIT :limit")
    suspend fun playCountSongs(limit: Int = PLAY_COUNT_LIMIT): List<PlayCountEntity>

    @Query("SELECT * FROM PlayCountEntity WHERE play_count > 0 ORDER BY play_count DESC LIMIT :limit")
    fun playCountSongsFlow(limit: Int = PLAY_COUNT_LIMIT): Flow<List<PlayCountEntity>>

    @Query(
        """
        SELECT artist_id AS artistId, MAX(artist_name) AS artistName, SUM(play_count) AS playCount,
            (SELECT COALESCE(SUM(play_count), 0) FROM PlayCountEntity WHERE play_count > 0) AS totalPlayCount
        FROM PlayCountEntity
        WHERE play_count > 0
        GROUP BY artist_id
        ORDER BY playCount DESC, artist_id ASC
        LIMIT :limit
        """,
    )
    suspend fun topArtistsByPlayCount(limit: Int = PLAY_COUNT_LIMIT): List<ArtistIdPlayCount>

    @Query(
        """
        SELECT artist_id AS artistId, MAX(artist_name) AS artistName, SUM(play_count) AS playCount,
            (SELECT COALESCE(SUM(play_count), 0) FROM PlayCountEntity WHERE play_count > 0) AS totalPlayCount
        FROM PlayCountEntity
        WHERE play_count > 0
        GROUP BY artist_id
        ORDER BY playCount DESC, artist_id ASC
        LIMIT :limit
        """,
    )
    fun topArtistsByPlayCountFlow(limit: Int = PLAY_COUNT_LIMIT): Flow<List<ArtistIdPlayCount>>

    @Query("DELETE FROM PlayCountEntity")
    suspend fun clearPlayCount()
}
