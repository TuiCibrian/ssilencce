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

package com.ssilencce.ui.adapters

import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isGone
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.ssilencce.R
import com.ssilencce.coil.playlistImage
import com.ssilencce.data.local.room.PlaylistWithSongs
import com.ssilencce.data.model.ContentType
import com.ssilencce.extensions.media.asNumberOfSongs
import com.ssilencce.ui.IPlaylistCallback
import com.ssilencce.ui.component.base.AbsMultiSelectAdapter
import com.ssilencce.ui.component.base.MediaEntryViewHolder
import com.ssilencce.ui.component.menu.OnClickMenu
import com.ssilencce.ui.screen.player.PlayerViewModel
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

/** Shortcut rows shown above the user playlists on the Playlists tab. */
enum class PlaylistHeaderItem(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val contentType: ContentType? = null,
) {
    AllSongs(R.string.all_songs_label, R.drawable.ic_music_note_24dp),
    Favorites(R.string.favorites_label, R.drawable.ic_favorite_24dp, ContentType.Favorites),
    RecentlyAdded(R.string.recently_added_label, R.drawable.ic_library_add_24dp, ContentType.RecentSongs),
    RecentlyPlayed(R.string.recently_played_label, R.drawable.ic_history_24dp, ContentType.History),
    MostPlayed(R.string.most_played_label, R.drawable.ic_trending_up_24dp, ContentType.TopTracks),
    NotPlayed(R.string.not_played_label, R.drawable.ic_not_played_24dp, ContentType.NotRecentlyPlayed),
}

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistAdapter(
    activity: AppCompatActivity,
    dataSet: List<PlaylistWithSongs>,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val callback: IPlaylistCallback? = null,
    private val onHeaderClick: (PlaylistHeaderItem) -> Unit = {},
    private val onNewPlaylist: () -> Unit = {},
) : AbsMultiSelectAdapter<RecyclerView.ViewHolder, PlaylistWithSongs>(activity, R.menu.menu_playlists_selection) {
    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Any>, _: List<Any> ->
        notifyDataSetChanged()
    }

    /** Shows the "no playlists" row only when the library itself has no user playlists. */
    var showEmptyState: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            notifyDataSetChanged()
        }

    private val headerItemCount: Int
        get() = PlaylistHeaderItem.entries.size + 2 + if (showEmptyState) 1 else 0

    fun isHeaderPosition(position: Int): Boolean = position < headerItemCount

    init {
        setHasStableIds(true)
    }

    override fun getItemViewType(position: Int): Int =
        when {
            position < PlaylistHeaderItem.entries.size -> TYPE_HEADER_ACTION
            position == PlaylistHeaderItem.entries.size -> TYPE_SECTION
            position == PlaylistHeaderItem.entries.size + 1 -> TYPE_NEW_PLAYLIST
            showEmptyState && position == PlaylistHeaderItem.entries.size + 2 -> TYPE_EMPTY
            else -> TYPE_PLAYLIST
        }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER_ACTION -> HeaderActionViewHolder(inflater.inflate(R.layout.item_playlist_action, parent, false))
            TYPE_SECTION -> StaticViewHolder(inflater.inflate(R.layout.item_playlist_section, parent, false))
            TYPE_NEW_PLAYLIST -> NewPlaylistViewHolder(inflater.inflate(R.layout.item_playlist_new, parent, false))
            TYPE_EMPTY -> StaticViewHolder(inflater.inflate(R.layout.item_playlist_empty, parent, false))
            else -> PlaylistViewHolder(inflater.inflate(itemLayoutRes, parent, false))
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        when (holder) {
            is HeaderActionViewHolder -> holder.bind(PlaylistHeaderItem.entries[position])
            is NewPlaylistViewHolder -> holder.bind()
            is PlaylistViewHolder -> bindPlaylist(holder, position - headerItemCount)
        }
    }

    private fun bindPlaylist(
        holder: PlaylistViewHolder,
        position: Int,
    ) {
        val playlist = dataSet.getOrNull(position) ?: return
        val isChecked = isChecked(playlist)
        holder.itemView.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = playlist.playlistEntity.playlistName
        if (holder.text != null) {
            holder.text.text = playlist.songCount.asNumberOfSongs(holder.itemView.context)
        }
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = playlist.playlistEntity.playlistName
        } else {
            holder.image?.transitionName = playlist.playlistEntity.playlistName
        }
        holder.image?.playlistImage(playlist)
    }

    override fun getItemId(position: Int): Long =
        if (isHeaderPosition(position)) {
            -position.toLong() - 1
        } else {
            dataSet[position - headerItemCount].playlistEntity.playListId
        }

    override fun getItemCount(): Int = headerItemCount + dataSet.size

    override fun getIdentifier(position: Int): PlaylistWithSongs? = if (isHeaderPosition(position)) null else dataSet.getOrNull(position - headerItemCount)

    override fun getName(item: PlaylistWithSongs): String = item.playlistEntity.playlistName

    override fun onMultipleItemAction(
        menuItem: MenuItem,
        selection: List<PlaylistWithSongs>,
    ) {
        callback?.playlistsMenuItemClick(selection, menuItem)
    }

    private inner class HeaderActionViewHolder(
        itemView: View,
    ) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.header_icon)
        private val title: TextView = itemView.findViewById(R.id.header_title)

        fun bind(item: PlaylistHeaderItem) {
            icon.setImageResource(item.iconRes)
            title.setText(item.titleRes)
            itemView.setOnClickListener { onHeaderClick(item) }
        }
    }

    private inner class NewPlaylistViewHolder(
        itemView: View,
    ) : RecyclerView.ViewHolder(itemView) {
        private val button: MaterialButton = itemView.findViewById(R.id.new_playlist)

        fun bind() {
            button.setOnClickListener { onNewPlaylist() }
        }
    }

    private class StaticViewHolder(
        itemView: View,
    ) : RecyclerView.ViewHolder(itemView)

    inner class PlaylistViewHolder(
        itemView: View,
    ) : MediaEntryViewHolder(itemView) {
        init {
            menu?.setOnClickListener(
                object : OnClickMenu() {
                    override val popupMenuRes: Int
                        get() = R.menu.menu_item_playlist

                    override fun onMenuItemClick(item: MenuItem): Boolean {
                        val playlist = playlist ?: return false
                        return callback?.playlistMenuItemClick(playlist, item) ?: false
                    }
                },
            )
            play?.setOnClickListener {
                playlist?.let { playlist ->
                    getViewModel<PlayerViewModel>()?.openPlaylist(playlist.playlistEntity)
                }
            }
        }

        private val playlist: PlaylistWithSongs?
            get() = getIdentifier(bindingAdapterPosition)

        override fun onClick(view: View) {
            val playlist = getIdentifier(bindingAdapterPosition) ?: return
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                callback?.playlistClick(playlist)
            }
        }

        override fun onLongClick(view: View): Boolean = getIdentifier(bindingAdapterPosition) != null && toggleChecked(bindingAdapterPosition)
    }

    companion object {
        private const val TYPE_HEADER_ACTION = 0
        private const val TYPE_SECTION = 1
        private const val TYPE_NEW_PLAYLIST = 2
        private const val TYPE_EMPTY = 3
        private const val TYPE_PLAYLIST = 4
    }
}
