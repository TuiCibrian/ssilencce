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

package com.ssilencce.data.model

/**
 * Local listener identity. The avatar is not part of this value: it lives in an internal file and
 * is exposed only through [avatarPath] so the database never stores image bytes.
 */
data class UserProfile(
    val username: String = "",
    val bio: String = "",
    val avatarPath: String? = null,
    val avatarUpdatedAt: Long = 0L,
    val favoriteLyric: String? = null,
    val favoriteLyricTitle: String? = null,
    val favoriteLyricArtist: String? = null,
) {
    val hasIdentity: Boolean
        get() = username.isNotBlank() || bio.isNotBlank()

    val hasAvatar: Boolean
        get() = avatarPath != null

    val hasFavoriteLyric: Boolean
        get() = !favoriteLyric.isNullOrBlank()

    val monogram: String
        get() =
            username
                .trim()
                .firstOrNull()
                ?.uppercaseChar()
                ?.toString()
                .orEmpty()

    companion object {
        val Empty = UserProfile()
    }
}
