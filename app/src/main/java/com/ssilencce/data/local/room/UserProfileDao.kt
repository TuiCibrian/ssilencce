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

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = ${UserProfileEntity.SINGLE_PROFILE_ID} LIMIT 1")
    suspend fun profile(): UserProfileEntity?

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)

    @Query(
        """
        UPDATE user_profile
        SET favorite_lyric = :line, favorite_lyric_title = :title,
            favorite_lyric_artist = :artist, updated_at = :updatedAt
        WHERE id = ${UserProfileEntity.SINGLE_PROFILE_ID}
        """,
    )
    suspend fun updateFavoriteLyric(
        line: String?,
        title: String?,
        artist: String?,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE user_profile
        SET avatar_updated_at = :avatarUpdatedAt, updated_at = :updatedAt
        WHERE id = ${UserProfileEntity.SINGLE_PROFILE_ID}
        """,
    )
    suspend fun updateAvatarTimestamp(
        avatarUpdatedAt: Long,
        updatedAt: Long,
    )

    @Query("DELETE FROM user_profile")
    suspend fun clear()
}
