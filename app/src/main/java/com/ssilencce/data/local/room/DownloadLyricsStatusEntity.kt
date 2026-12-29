/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ssilencce.core.model.download.LyricsStatus

/**
 * Per-song lyrics outcome of the download pipeline (guide section 5), keyed by
 * the downloaded file path. [songId] is filled once the targeted MediaStore
 * rescan makes the song visible to the library.
 */
@Entity(tableName = "lyrics_status")
data class DownloadLyricsStatusEntity(
    @PrimaryKey
    @ColumnInfo(name = "song_path")
    val songPath: String,
    @ColumnInfo(name = "song_id")
    val songId: Long?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
) {
    fun toStatus(): LyricsStatus? = runCatching { LyricsStatus.valueOf(status) }.getOrNull()
}
