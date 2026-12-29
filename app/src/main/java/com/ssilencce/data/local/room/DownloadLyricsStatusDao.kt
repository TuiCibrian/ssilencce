/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.local.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface DownloadLyricsStatusDao {
    @Query("SELECT * FROM lyrics_status")
    suspend fun all(): List<DownloadLyricsStatusEntity>

    @Query("SELECT * FROM lyrics_status WHERE song_path = :songPath LIMIT 1")
    suspend fun byPath(songPath: String): DownloadLyricsStatusEntity?

    @Query("SELECT * FROM lyrics_status WHERE song_id = :songId LIMIT 1")
    suspend fun bySongId(songId: Long): DownloadLyricsStatusEntity?

    @Upsert
    suspend fun upsert(entity: DownloadLyricsStatusEntity)

    @Query("DELETE FROM lyrics_status WHERE song_path = :songPath")
    suspend fun deleteByPath(songPath: String)
}
