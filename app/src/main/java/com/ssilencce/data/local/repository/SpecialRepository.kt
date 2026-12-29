/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ssilencce.data.local.repository

import android.provider.MediaStore.Audio.AudioColumns
import com.ssilencce.core.model.filesystem.FileSystemQuery
import com.ssilencce.core.model.filesystem.StorageDevice
import com.ssilencce.core.sort.SongSortMode
import com.ssilencce.core.sort.YearSortMode
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.ReleaseYear
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.files.getCanonicalPathSafe
import com.ssilencce.util.Preferences
import com.ssilencce.util.StorageUtil
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface SpecialRepository {
    suspend fun releaseYears(): List<ReleaseYear>

    suspend fun releaseYear(year: Int): ReleaseYear

    suspend fun songsByYear(
        year: Int,
        query: String?,
    ): List<Song>

    suspend fun musicFolders(): FileSystemQuery

    suspend fun folderByPath(path: String): Folder

    suspend fun songsByFolder(
        path: String,
        includeSubfolders: Boolean,
    ): List<Song>

    suspend fun songsByFolder(
        path: String,
        query: String,
    ): List<Song>

    suspend fun musicFilesInPath(
        path: String,
        recursiveSubfolders: Boolean = true,
    ): FileSystemQuery

    /** Drops the cached hierarchical folder index; the next query rebuilds it from one scan. */
    fun invalidateFolderCache()
}

class RealSpecialRepository(
    private val songRepository: RealSongRepository,
    private val inclExclDao: InclExclDao,
) : SpecialRepository {
    @Volatile
    private var folderTreeCache: FolderTree? = null

    @Volatile
    private var folderTreeGeneration: Int = 0
    private val folderTreeMutex = Mutex()

    override fun invalidateFolderCache() {
        folderTreeGeneration++
        folderTreeCache = null
    }

    /**
     * Explicit library folder selection: the setup wizard include paths (an exclusive library) or,
     * when no include paths exist, the explicitly chosen main/start folder. An untouched default
     * (or a storage-volume root) keeps the storage-root hierarchy.
     */
    private suspend fun selectedLibraryFolders(storageVolumes: List<StorageDevice>): List<String> {
        val includes =
            if (Preferences.whitelistEnabled) {
                runCatching { inclExclDao.whitelistPaths().map { it.path } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        if (includes.isNotEmpty()) return includes
        if (!Preferences.isStartDirectoryExplicitlySet) return emptyList()
        val startPath = Preferences.startDirectory.getCanonicalPathSafe()
        if (startPath.isBlank() || startPath == "/") return emptyList()
        val isVolumeRoot =
            storageVolumes.any {
                it.filePath.trimEnd('/').equals(startPath.trimEnd('/'), ignoreCase = true)
            }
        return if (isVolumeRoot) emptyList() else listOf(startPath)
    }

    private suspend fun folderTree(): FolderTree {
        folderTreeCache?.let { return it }
        return folderTreeMutex.withLock {
            folderTreeCache?.let { return@withLock it }
            val generation = folderTreeGeneration
            val storageVolumes = StorageUtil.refreshStorageVolumes()
            FolderTree
                .build(
                    songs = songRepository.songs(),
                    storageVolumes = storageVolumes,
                    selectedFolders = selectedLibraryFolders(storageVolumes),
                ).also { tree ->
                    if (generation == folderTreeGeneration) {
                        folderTreeCache = tree
                    }
                }
        }
    }

    override suspend fun releaseYears(): List<ReleaseYear> {
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor("${AudioColumns.YEAR} > 0", null),
            )
        val grouped = songs.groupBy { it.year }
        val years = grouped.map { ReleaseYear(it.key, it.value) }
        return with(YearSortMode.AllYears) { years.sorted() }
    }

    override suspend fun releaseYear(year: Int): ReleaseYear {
        val songs =
            songRepository.songs(
                songRepository.makeSongCursor(
                    selection = "${AudioColumns.YEAR}=?",
                    selectionValues = arrayOf(year.toString()),
                ),
            )
        return ReleaseYear(year, with(SongSortMode.YearSongs) { songs.sorted() })
    }

    override suspend fun songsByYear(
        year: Int,
        query: String?,
    ): List<Song> {
        val cursor =
            if (query.isNullOrEmpty()) {
                songRepository.makeSongCursor(
                    selection = "${AudioColumns.YEAR}=?",
                    selectionValues = arrayOf(year.toString()),
                )
            } else {
                val pattern = RealSongRepository.generateSearchPattern(query)
                songRepository.makeSongCursor(
                    selection = "${AudioColumns.YEAR}=? AND (${pattern.first})",
                    selectionValues = arrayOf(year.toString()) + pattern.second,
                )
            }
        return songRepository.songs(cursor)
    }

    override suspend fun musicFolders(): FileSystemQuery = folderTree().flatQuery()

    override suspend fun folderByPath(path: String): Folder {
        val folder = folderTree().folderByPath(path) ?: return Folder(path, emptyList())
        return Folder(
            filePath = folder.filePath,
            musicFiles = with(SongSortMode.FolderSongs) { folder.songs.sorted() },
            totalSongCount = folder.totalSongCount,
            subfolderCount = folder.subfolderCount,
        )
    }

    override suspend fun songsByFolder(
        path: String,
        includeSubfolders: Boolean,
    ): List<Song> {
        val songs = folderTree().songsIn(path, includeSubfolders)
        return with(SongSortMode.FolderSongs) { songs.sorted() }
    }

    override suspend fun songsByFolder(
        path: String,
        query: String,
    ): List<Song> {
        val pattern = RealSongRepository.generateSearchPattern(query)
        val cursor =
            songRepository.makeSongCursor(
                selection = pattern.first,
                selectionValues = pattern.second,
            )
        return songRepository.songs(cursor).filter { song ->
            path == song.folderPath()
        }
    }

    override suspend fun musicFilesInPath(
        path: String,
        recursiveSubfolders: Boolean,
    ): FileSystemQuery = folderTree().query(path)

    private fun Song.folderPath() = data.substringBeforeLast("/", missingDelimiterValue = "")
}
