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

package com.ssilencce.ui.adapters

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.ssilencce.R
import com.ssilencce.coil.DEFAULT_SONG_IMAGE
import com.ssilencce.coil.placeholderDrawableRes
import com.ssilencce.core.model.action.SongClickBehavior
import com.ssilencce.core.model.filesystem.FileSystemItem
import com.ssilencce.core.model.filesystem.StorageDevice
import com.ssilencce.core.model.sort.SortKey
import com.ssilencce.core.sort.FileSortMode
import com.ssilencce.data.model.Folder
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.isActivated
import com.ssilencce.extensions.media.asReadableTrackNumber
import com.ssilencce.extensions.media.songInfo
import com.ssilencce.extensions.resources.useAsIcon
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.ui.IFileCallback
import com.ssilencce.ui.adapters.song.SongListInfoBinder
import com.ssilencce.ui.component.base.AbsMultiSelectAdapter
import com.ssilencce.ui.component.base.MediaEntryViewHolder
import com.ssilencce.ui.component.menu.OnClickMenu
import com.ssilencce.ui.screen.player.video.SongVideoActions

class FileAdapter(
    activity: FragmentActivity,
    files: List<FileSystemItem>,
    private val itemLayoutRes: Int,
    private var sortMode: FileSortMode,
    var songClickBehavior: SongClickBehavior,
    var playOptionAlwaysVisible: Boolean,
    private val callback: IFileCallback?,
    headerView: View? = null,
) : AbsMultiSelectAdapter<RecyclerView.ViewHolder, FileSystemItem>(activity, R.menu.menu_media_selection) {
    var files: List<FileSystemItem> = files
        private set

    /**
     * Optional full-width row shown above [files] (for example the folder "Play all" header).
     * The owner keeps its content in sync; the adapter only reserves the position.
     */
    var headerView: View? = headerView
        @SuppressLint("NotifyDataSetChanged")
        set(value) {
            if (field === value) return
            field = value
            notifyDataSetChanged()
        }

    private val headerOffset: Int
        get() = if (headerView != null) 1 else 0

    fun isHeaderPosition(position: Int): Boolean = headerView != null && position == 0

    private fun fileAt(position: Int): FileSystemItem? = files.getOrNull(position - headerOffset)

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        if (viewType == VIEW_TYPE_HEADER) {
            return HeaderViewHolder(headerView!!)
        }
        val itemView =
            if (viewType == VIEW_TYPE_FOLDER || viewType == VIEW_TYPE_SONG) {
                LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
            } else {
                LayoutInflater.from(parent.context).inflate(R.layout.item_list, parent, false)
            }
        return ViewHolder(itemView, viewType)
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        if (holder !is ViewHolder) return
        val file = fileAt(position) ?: return
        val isChecked = isChecked(file)
        holder.isActivated = isChecked
        holder.menu?.isGone = isChecked || getItemViewType(position) == VIEW_TYPE_OTHER
        holder.title?.text = getFileTitle(file)
        holder.text?.text = getFileText(file)
        SongListInfoBinder.bind(holder.textExtra, holder.itemView.context, file as? Song)
        if (getItemViewType(position) == VIEW_TYPE_SONG) {
            holder.image?.load(file) {
                placeholderDrawableRes(holder.itemView.context, DEFAULT_SONG_IMAGE)
            }
        } else {
            holder.image?.setImageDrawable(getFileIcon(holder, file))
        }
    }

    private fun getFileTitle(file: FileSystemItem): CharSequence =
        if (file is Song) {
            if (sortMode.selectedKey == SortKey.FileName) {
                file.fileName
            } else {
                file.title
            }
        } else {
            file.fileName
        }

    private fun getFileText(file: FileSystemItem): CharSequence? =
        when (file) {
            is Song -> {
                when (sortMode.selectedKey) {
                    SortKey.Track -> {
                        buildInfoString(
                            file.trackNumber
                                .asReadableTrackNumber()
                                .takeIf { it > 0 }
                                ?.toString() ?: "-",
                            file.songInfo(),
                        )
                    }

                    else -> {
                        file.songInfo()
                    }
                }
            }

            // Folder levels are a pure navigation tree: the row shows only the folder name.
            else -> {
                null
            }
        }

    private fun getFileIcon(
        holder: ViewHolder,
        file: FileSystemItem,
    ): Drawable? {
        val iconRes =
            when (file) {
                is StorageDevice -> file.iconRes
                is Folder -> file.iconRes.takeIf { it != 0 } ?: R.drawable.ic_folder_24dp
                else -> R.drawable.ic_folder_24dp
            }
        if (iconRes != 0) {
            return AppCompatResources.getDrawable(holder.itemView.context, iconRes)
        }
        return null
    }

    override fun getItemCount(): Int = headerOffset + files.size

    override fun getItemId(position: Int): Long =
        if (isHeaderPosition(position)) {
            HEADER_ITEM_ID
        } else {
            fileAt(position)?.fileId ?: RecyclerView.NO_ID
        }

    override fun getItemViewType(position: Int): Int {
        if (isHeaderPosition(position)) return VIEW_TYPE_HEADER
        return when (fileAt(position)) {
            is Song -> VIEW_TYPE_SONG
            is Folder -> VIEW_TYPE_FOLDER
            else -> VIEW_TYPE_OTHER
        }
    }

    override fun getIdentifier(position: Int): FileSystemItem? =
        when (getItemViewType(position)) {
            VIEW_TYPE_SONG, VIEW_TYPE_FOLDER -> fileAt(position)
            else -> null
        }

    override fun getName(item: FileSystemItem): String = item.fileName

    override fun onMultipleItemAction(
        menuItem: MenuItem,
        selection: List<FileSystemItem>,
    ) {
        callback?.filesMenuItemClick(selection, menuItem)
    }

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(
        files: List<FileSystemItem>,
        sortMode: FileSortMode,
    ) {
        this.files = files
        this.sortMode = sortMode
        notifyDataSetChanged()
    }

    private class HeaderViewHolder(
        itemView: View,
    ) : RecyclerView.ViewHolder(itemView)

    inner class ViewHolder(
        itemView: View,
        itemViewType: Int,
    ) : MediaEntryViewHolder(itemView) {
        private val currentFile: FileSystemItem?
            get() = fileAt(bindingAdapterPosition)

        private val filePopupMenuResource: Int
            get() =
                when (itemViewType) {
                    VIEW_TYPE_SONG -> R.menu.menu_item_song
                    VIEW_TYPE_FOLDER -> R.menu.menu_item_directory
                    else -> 0
                }

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                currentFile?.let { callback?.fileClick(it) }
            }
        }

        override fun onLongClick(view: View): Boolean {
            toggleChecked(bindingAdapterPosition)
            return true
        }

        init {
            text?.isVisible = itemViewType == VIEW_TYPE_SONG
            if (itemViewType != VIEW_TYPE_SONG) {
                image?.useAsIcon()
            }
            if (itemViewType != VIEW_TYPE_OTHER) {
                menu?.setOnClickListener(
                    object : OnClickMenu() {
                        override val popupMenuRes: Int
                            get() = filePopupMenuResource

                        override fun onPreparePopup(menu: Menu) {
                            menu
                                .findItem(R.id.action_play)
                                ?.isVisible = !songClickBehavior.isAbleToPlay || playOptionAlwaysVisible
                            val songId = (currentFile as? Song)?.id ?: return
                            SongVideoActions.prepareSongMenu(menu, itemView.context, songId)
                        }

                        override fun onMenuItemClick(item: MenuItem): Boolean {
                            val file = currentFile ?: return false
                            return callback?.fileMenuItemClick(file, item) == true
                        }
                    },
                )
            }
        }
    }

    companion object {
        const val VIEW_TYPE_OTHER = 0
        const val VIEW_TYPE_FOLDER = 1
        const val VIEW_TYPE_SONG = 2
        const val VIEW_TYPE_HEADER = 3

        private const val HEADER_ITEM_ID = Long.MIN_VALUE
    }
}
