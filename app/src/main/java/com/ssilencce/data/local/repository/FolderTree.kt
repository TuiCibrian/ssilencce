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

package com.ssilencce.data.local.repository

import com.ssilencce.R
import com.ssilencce.core.model.filesystem.FileSystemQuery
import com.ssilencce.core.model.filesystem.StorageDevice
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.Song

/**
 * Immutable index of the music folders built from one library scan. It answers the level queries
 * of the hierarchical Folders tab without touching MediaStore again: direct songs, child folders
 * and the total folder/song counts below each level are precomputed.
 *
 * All paths are looked up case-insensitively; the original spelling is kept for display.
 */
class FolderTree private constructor(
    private val displayPaths: Map<String, String>,
    private val directSongs: Map<String, List<Song>>,
    private val childFolderKeys: Map<String, List<String>>,
    private val totalSongCounts: Map<String, Int>,
    private val totalFolderCounts: Map<String, Int>,
    private val totalDateAdded: Map<String, Long>,
    private val totalDateModified: Map<String, Long>,
    private val roots: Map<String, Root>,
    private val allFolderKeys: Set<String>,
    /** Set when the user selected a single library folder: it is opened directly as the root. */
    private val singleSelectedRoot: Root?,
) {
    fun rootQuery(): FileSystemQuery {
        val singleRoot = singleSelectedRoot
        if (singleRoot != null) {
            return levelQuery(singleRoot.key, singleRoot.path, isHierarchyRoot = true)
        }
        return FileSystemQuery(
            name = null,
            path = null,
            parentPath = null,
            children = roots.values.map(::rootItem),
            isStorageRoot = true,
            isHierarchyRoot = true,
            totalSongCount = roots.keys.sumOf { totalSongCounts[it] ?: 0 },
        )
    }

    /**
     * A level of the hierarchy. An empty/null [path] is the storage root; paths that are not part
     * of the scan produce an empty level so the caller can fall back to the root.
     */
    fun query(path: String?): FileSystemQuery {
        if (path.isNullOrBlank()) return rootQuery()
        val key = normalize(path)
        val displayPath = displayPaths[key] ?: path.trimEnd('/')
        if (key !in allFolderKeys) {
            return FileSystemQuery(
                name = displayPath.substringAfterLast('/'),
                path = displayPath,
                parentPath = "",
                children = emptyList(),
            )
        }
        return levelQuery(
            key = key,
            displayPath = displayPath,
            // A single selected library folder is the top of the hierarchy: going up would leave
            // the user's chosen library, so back exits the tab instead.
            isHierarchyRoot = singleSelectedRoot?.key == key,
        )
    }

    private fun levelQuery(
        key: String,
        displayPath: String,
        isHierarchyRoot: Boolean,
    ): FileSystemQuery {
        val root = roots[key]
        val children =
            buildList {
                childFolderKeys[key].orEmpty().forEach { childKey -> add(folderItem(childKey)) }
                addAll(directSongs[key].orEmpty())
            }
        return FileSystemQuery(
            name = root?.name ?: displayPath.substringAfterLast('/'),
            path = displayPath,
            parentPath = if (root != null) "" else displayPath.substringBeforeLast('/'),
            children = children,
            isHierarchyRoot = isHierarchyRoot,
            breadcrumbs = breadcrumbsFor(key, displayPath),
            totalSongCount = totalSongCounts[key] ?: 0,
        )
    }

    /** Every folder that has songs directly inside it, for the linear view. */
    fun flatQuery(): FileSystemQuery =
        FileSystemQuery(
            directSongs.keys
                .sortedBy { displayPaths[it].orEmpty().lowercase() }
                .map { key -> Folder(displayPaths[key] ?: key, directSongs[key].orEmpty()) },
        )

    fun folderByPath(path: String): Folder? {
        val key = normalize(path)
        if (displayPaths[key] == null) return null
        return folderItem(key)
    }

    fun songsIn(
        path: String,
        includeSubfolders: Boolean,
    ): List<Song> {
        val key = normalize(path)
        if (!includeSubfolders) return directSongs[key].orEmpty()
        val prefix = "$key/"
        return directSongs
            .asSequence()
            .filter { (folderKey, _) -> folderKey == key || folderKey.startsWith(prefix) }
            .flatMap { it.value.asSequence() }
            .toList()
    }

    private fun rootItem(root: Root): Folder =
        Folder(
            filePath = root.path,
            musicFiles = directSongs[root.key].orEmpty(),
            totalSongCount = totalSongCounts[root.key] ?: 0,
            subfolderCount = totalFolderCounts[root.key] ?: 0,
            displayName = root.name,
            iconRes = root.iconRes,
            fileDateAdded = totalDateAdded[root.key] ?: -1,
            fileDateModified = totalDateModified[root.key] ?: -1,
        )

    private fun folderItem(key: String): Folder =
        Folder(
            filePath = displayPaths[key] ?: key,
            musicFiles = directSongs[key].orEmpty(),
            totalSongCount = totalSongCounts[key] ?: 0,
            subfolderCount = totalFolderCounts[key] ?: 0,
            fileDateAdded = totalDateAdded[key] ?: -1,
            fileDateModified = totalDateModified[key] ?: -1,
        )

    private fun breadcrumbsFor(
        key: String,
        displayPath: String,
    ): List<FileSystemQuery.Breadcrumb> {
        val root = rootFor(key) ?: return emptyList()
        val breadcrumbs = mutableListOf(FileSystemQuery.Breadcrumb(root.name, root.path))
        if (key == root.key) return breadcrumbs
        var accumulatedKey = root.key
        var accumulatedPath = root.path
        displayPath
            .substring(root.path.length.coerceAtMost(displayPath.length), displayPath.length)
            .split('/')
            .filter { it.isNotEmpty() }
            .forEach { segment ->
                accumulatedKey = "$accumulatedKey/${segment.lowercase()}"
                accumulatedPath = displayPaths[accumulatedKey] ?: "$accumulatedPath/$segment"
                breadcrumbs.add(
                    FileSystemQuery.Breadcrumb(
                        accumulatedPath.substringAfterLast('/'),
                        accumulatedPath,
                    ),
                )
            }
        return breadcrumbs
    }

    private fun rootFor(key: String): Root? =
        roots.values
            .filter { key == it.key || key.startsWith("${it.key}/") }
            .maxByOrNull { it.key.length }

    private data class Root(
        val key: String,
        val path: String,
        val name: String,
        val iconRes: Int,
    )

    companion object {
        /**
         * @param selectedFolders library folders chosen by the user (setup wizard include paths).
         * When they are not empty, the hierarchy starts there instead of at the storage volumes.
         */
        fun build(
            songs: List<Song>,
            storageVolumes: List<StorageDevice>,
            selectedFolders: List<String> = emptyList(),
        ): FolderTree {
            val songsByFolder = HashMap<String, MutableList<Song>>()
            val displayPaths = HashMap<String, String>()
            songs.forEach { song ->
                val folderPath = song.data.substringBeforeLast('/', missingDelimiterValue = "")
                if (folderPath.isEmpty()) return@forEach
                val key = normalize(folderPath)
                songsByFolder.getOrPut(key) { ArrayList() }.add(song)
                displayPaths.putIfAbsent(key, folderPath)
            }

            // Keep the original spelling, collapse duplicates and drop folders nested inside
            // another selected folder (they are already reachable from the outer one).
            val selectedDisplay = LinkedHashMap<String, String>()
            selectedFolders.forEach { folder ->
                val path = folder.trim().trimEnd('/')
                if (path.isNotEmpty()) selectedDisplay.putIfAbsent(normalize(path), path)
            }
            val outermostSelected =
                selectedDisplay.filterKeys { key ->
                    selectedDisplay.keys.none { other -> other != key && key.startsWith("$other/") }
                }
            val selectedWithMusic =
                outermostSelected.filterKeys { key ->
                    songsByFolder.keys.any { folderKey -> folderKey == key || folderKey.startsWith("$key/") }
                }

            val roots = linkedMapOf<String, Root>()
            if (songsByFolder.isNotEmpty()) {
                if (selectedWithMusic.isNotEmpty()) {
                    selectedWithMusic.forEach { (key, path) ->
                        val volume = storageVolumes.firstOrNull { normalize(it.filePath) == key }
                        roots[key] =
                            Root(
                                key = key,
                                path = path,
                                name = volume?.fileName ?: path.substringAfterLast('/'),
                                iconRes = volume?.iconRes ?: R.drawable.ic_folder_24dp,
                            )
                        displayPaths.putIfAbsent(key, path)
                    }
                } else {
                    storageVolumes.forEach { volume ->
                        val volumePath = volume.filePath.trimEnd('/')
                        if (volumePath.isEmpty()) return@forEach
                        val key = normalize(volumePath)
                        val hasMusic = songsByFolder.keys.any { it == key || it.startsWith("$key/") }
                        if (hasMusic) {
                            roots[key] = Root(key, volumePath, volume.fileName, volume.iconRes)
                            displayPaths.putIfAbsent(key, volumePath)
                        }
                    }
                    songsByFolder.keys.forEach { folderKey ->
                        if (roots.keys.any { folderKey == it || folderKey.startsWith("$it/") }) return@forEach
                        val syntheticPath = "/" + folderKey.removePrefix("/").substringBefore('/')
                        val syntheticKey = normalize(syntheticPath)
                        roots.getOrPut(syntheticKey) {
                            Root(
                                key = syntheticKey,
                                path = syntheticPath,
                                name = syntheticPath.substringAfterLast('/'),
                                iconRes = R.drawable.ic_folder_24dp,
                            )
                        }
                        displayPaths.putIfAbsent(syntheticKey, syntheticPath)
                    }
                }
            }
            if (roots.isEmpty() || songsByFolder.isEmpty()) {
                return FolderTree(
                    displayPaths = emptyMap(),
                    directSongs = emptyMap(),
                    childFolderKeys = emptyMap(),
                    totalSongCounts = emptyMap(),
                    totalFolderCounts = emptyMap(),
                    totalDateAdded = emptyMap(),
                    totalDateModified = emptyMap(),
                    roots = emptyMap(),
                    allFolderKeys = emptySet(),
                    singleSelectedRoot = null,
                )
            }

            val rootKeyByFolder = HashMap<String, String?>()

            fun rootKeyFor(key: String): String? =
                rootKeyByFolder.getOrPut(key) {
                    roots.keys
                        .filter { key == it || key.startsWith("$it/") }
                        .maxByOrNull { it.length }
                }

            val allFolderKeys = HashSet<String>()
            songsByFolder.keys.forEach { folderKey ->
                val rootKey = rootKeyFor(folderKey) ?: return@forEach
                var currentKey = folderKey
                var currentPath = displayPaths.getValue(folderKey)
                while (true) {
                    allFolderKeys.add(currentKey)
                    displayPaths.putIfAbsent(currentKey, currentPath)
                    if (currentKey == rootKey) break
                    val parentKey = currentKey.substringBeforeLast('/', missingDelimiterValue = "")
                    if (parentKey.isEmpty()) break
                    currentKey = parentKey
                    currentPath = currentPath.substringBeforeLast('/', missingDelimiterValue = "")
                }
            }

            val childFolderKeys = HashMap<String, MutableList<String>>()
            allFolderKeys.forEach { key ->
                if (roots.containsKey(key)) return@forEach
                val parentKey = key.substringBeforeLast('/', missingDelimiterValue = "")
                if (parentKey.isEmpty()) return@forEach
                childFolderKeys.getOrPut(parentKey) { ArrayList() }.add(key)
            }

            val totalSongCounts = HashMap<String, Int>()
            val totalDateAdded = HashMap<String, Long>()
            val totalDateModified = HashMap<String, Long>()
            songsByFolder.forEach { (folderKey, songs) ->
                val rootKey = rootKeyFor(folderKey) ?: return@forEach
                val minDateAdded = songs.minOfOrNull { it.fileDateAdded } ?: -1
                val maxDateModified = songs.maxOfOrNull { it.fileDateModified } ?: -1
                var currentKey = folderKey
                while (true) {
                    totalSongCounts[currentKey] = (totalSongCounts[currentKey] ?: 0) + songs.size
                    if (minDateAdded >= 0) {
                        totalDateAdded[currentKey] =
                            minOf(totalDateAdded[currentKey] ?: Long.MAX_VALUE, minDateAdded)
                    }
                    if (maxDateModified >= 0) {
                        totalDateModified[currentKey] =
                            maxOf(totalDateModified[currentKey] ?: Long.MIN_VALUE, maxDateModified)
                    }
                    if (currentKey == rootKey) break
                    currentKey = currentKey.substringBeforeLast('/', missingDelimiterValue = "")
                }
            }

            val totalFolderCounts = HashMap<String, Int>()
            allFolderKeys.forEach { key ->
                val rootKey = rootKeyFor(key) ?: return@forEach
                if (key == rootKey) return@forEach
                var parentKey = key.substringBeforeLast('/', missingDelimiterValue = "")
                while (parentKey.isNotEmpty() && allFolderKeys.contains(parentKey)) {
                    totalFolderCounts[parentKey] = (totalFolderCounts[parentKey] ?: 0) + 1
                    if (parentKey == rootKey) break
                    parentKey = parentKey.substringBeforeLast('/', missingDelimiterValue = "")
                }
            }

            return FolderTree(
                displayPaths = displayPaths,
                directSongs = songsByFolder.mapValues { (_, songs) -> songs.toList() },
                childFolderKeys = childFolderKeys.mapValues { (_, keys) -> keys.toList() },
                totalSongCounts = totalSongCounts,
                totalFolderCounts = totalFolderCounts,
                totalDateAdded = totalDateAdded,
                totalDateModified = totalDateModified,
                roots = roots,
                allFolderKeys = allFolderKeys,
                singleSelectedRoot = roots.values.singleOrNull().takeIf { selectedWithMusic.isNotEmpty() },
            )
        }

        private fun normalize(path: String): String = path.trimEnd('/').lowercase()
    }
}
