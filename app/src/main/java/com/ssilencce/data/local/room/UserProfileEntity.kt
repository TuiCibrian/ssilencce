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

package com.ssilencce.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single local profile row. The avatar image itself is stored in an internal file; only its
 * revision timestamp lives here so image caches can be invalidated after a change.
 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = SINGLE_PROFILE_ID,
    @ColumnInfo(name = "username")
    val username: String,
    @ColumnInfo(name = "bio")
    val bio: String,
    @ColumnInfo(name = "favorite_lyric")
    val favoriteLyric: String?,
    @ColumnInfo(name = "favorite_lyric_title")
    val favoriteLyricTitle: String?,
    @ColumnInfo(name = "favorite_lyric_artist")
    val favoriteLyricArtist: String?,
    @ColumnInfo(name = "avatar_updated_at")
    val avatarUpdatedAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
) {
    companion object {
        const val SINGLE_PROFILE_ID = 1
    }
}
