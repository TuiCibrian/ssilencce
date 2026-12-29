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
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadJobDao {
    @Query("SELECT * FROM download_job ORDER BY created_at ASC, id ASC")
    fun observeAll(): Flow<List<DownloadJobEntity>>

    @Query("SELECT * FROM download_job WHERE stage = 'Done' ORDER BY updated_at DESC, created_at DESC LIMIT 10")
    fun observeRecent(): Flow<List<DownloadJobEntity>>

    @Query("SELECT * FROM download_job ORDER BY created_at ASC, id ASC")
    suspend fun all(): List<DownloadJobEntity>

    @Query("SELECT * FROM download_job WHERE id = :id LIMIT 1")
    suspend fun byId(id: String): DownloadJobEntity?

    @Query("SELECT * FROM download_job WHERE collection_id = :collectionId ORDER BY created_at ASC, id ASC")
    suspend fun byCollection(collectionId: String): List<DownloadJobEntity>

    @Query("SELECT DISTINCT collection_id FROM download_job WHERE collection_id IS NOT NULL")
    suspend fun collectionIds(): List<String>

    /** @return the row id, or -1 when the job already exists (enqueue is idempotent). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(job: DownloadJobEntity): Long

    @Upsert
    suspend fun upsert(job: DownloadJobEntity)

    @Query("DELETE FROM download_job WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_job WHERE stage IN ('Done', 'Skipped', 'Cancelled')")
    suspend fun deleteFinished()
}
