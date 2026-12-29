/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ssilencce.data.model

import androidx.annotation.DrawableRes
import com.ssilencce.core.model.filesystem.FileSystemItem
import com.ssilencce.data.SongProvider
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
class Folder(
    override val filePath: String,
    val musicFiles: List<FileSystemItem>,
    /** Songs inside this folder and all folders below it. */
    val totalSongCount: Int = musicFiles.count { it is Song },
    /** Folders with music below this folder. */
    val subfolderCount: Int = musicFiles.count { it is Folder },
    private val displayName: String? = null,
    @DrawableRes val iconRes: Int = 0,
    override val fileDateAdded: Long = musicFiles.minOfOrNull { it.fileDateAdded } ?: -1,
    override val fileDateModified: Long = musicFiles.maxOfOrNull { it.fileDateModified } ?: -1,
) : FileSystemItem,
    SongProvider {
    override val fileName: String
        get() = displayName ?: filePath.substringAfterLast("/")

    override val songs: List<Song>
        get() = musicFiles.filterIsInstance<Song>()

    val file: File
        get() = File(filePath)

    val songCount: Int
        get() = totalSongCount

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Folder) return false
        return filePath == other.filePath && musicFiles == other.musicFiles
    }

    override fun hashCode(): Int = 31 * filePath.hashCode() + musicFiles.hashCode()

    override fun toString(): String = "Folder(filePath='$filePath', musicFiles=$musicFiles)"

    companion object {
        val empty = Folder("", emptyList())
    }
}
