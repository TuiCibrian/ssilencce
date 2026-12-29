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
package com.ssilencce.core.model.filesystem

import com.ssilencce.core.sort.FileSortMode

class FileSystemQuery(
    val name: String?,
    val path: String?,
    val parentPath: String?,
    val children: List<FileSystemItem>,
    val isStorageRoot: Boolean = false,
    /** Storage/volume picker shown above the volume paths in hierarchical mode. */
    val isHierarchyRoot: Boolean = false,
    /** Tappable path from the storage volume to this level, including the volume entry. */
    val breadcrumbs: List<Breadcrumb> = emptyList(),
    /** Songs inside this level's folder and all folders below it; 0 outside a concrete folder level. */
    val totalSongCount: Int = 0,
) {
    constructor(children: List<FileSystemItem>) : this(null, null, null, children)

    val isFlatView: Boolean = path.isNullOrEmpty() && !isHierarchyRoot

    val canGoUp: Boolean = !isFlatView && !isHierarchyRoot

    fun getSortedChildren(sortMode: FileSortMode): List<FileSystemItem> = with(sortMode) { children.sorted() }

    fun getNavigableChildren(sortMode: FileSortMode): List<FileSystemItem> = getSortedChildren(sortMode)

    data class Breadcrumb(
        val name: String,
        val path: String,
    )
}
