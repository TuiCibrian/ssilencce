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
import android.view.View
import android.view.ViewGroup
import androidx.annotation.LayoutRes
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.R
import com.ssilencce.coil.DEFAULT_GENRE_IMAGE
import com.ssilencce.data.model.Genre
import com.ssilencce.extensions.isActivated
import com.ssilencce.extensions.loadPaletteImage
import com.ssilencce.extensions.media.asNumberOfSongs
import com.ssilencce.extensions.media.asSectionName
import com.ssilencce.extensions.resources.hide
import com.ssilencce.ui.IGenreCallback
import com.ssilencce.ui.component.base.MediaEntryViewHolder
import me.zhanghai.android.fastscroll.PopupTextProvider
import org.koin.core.component.KoinComponent
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

/**
 * @author Christians M. A. (mardous)
 */
class GenreAdapter(
    dataSet: List<Genre>,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val callback: IGenreCallback?,
) : RecyclerView.Adapter<GenreAdapter.ViewHolder>(),
    PopupTextProvider,
    KoinComponent {
    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Genre>, _: List<Genre> ->
        notifyDataSetChanged()
    }

    /** Pick mode (run-12 fw2): taps toggle the multi-selection instead of navigating. */
    var pickMode: Boolean = false

    /** Notified with the selection size whenever the pick selection changes. */
    var onPickSelectionChanged: ((Int) -> Unit)? = null

    private val pickedGenres = mutableListOf<Genre>()

    /** Currently picked genres, in selection order. */
    fun pickSelection(): List<Genre> = pickedGenres.toList()

    fun isPickSelected(genre: Genre): Boolean = pickedGenres.any { it.name == genre.name }

    private fun togglePickSelection(
        genre: Genre,
        position: Int,
    ) {
        if (!pickedGenres.removeAll { it.name == genre.name }) {
            pickedGenres.add(genre)
        }
        if (position >= 0) notifyItemChanged(position)
        onPickSelectionChanged?.invoke(pickedGenres.size)
    }

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): ViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
    ) {
        val genre = dataSet[position]
        if (pickMode) {
            holder.isActivated = isPickSelected(genre)
            ViewCompat.setStateDescription(
                holder.itemView,
                if (isPickSelected(genre)) holder.itemView.context.getString(R.string.downloads_pick_selected) else null,
            )
        }
        holder.title?.text = genre.name
        holder.text?.text = genre.songCount.asNumberOfSongs(holder.itemView.context)
        holder.loadPaletteImage(genre, DEFAULT_GENRE_IMAGE)
    }

    override fun getItemCount(): Int = dataSet.size

    override fun getItemId(position: Int): Long = dataSet[position].id

    override fun getPopupText(
        view: View,
        position: Int,
    ): CharSequence {
        val genre = dataSet.getOrNull(position) ?: return ""
        return if (genre.id != -1L) genre.name.asSectionName() else ""
    }

    inner class ViewHolder(
        itemView: View,
    ) : MediaEntryViewHolder(itemView) {
        private val genre: Genre
            get() = dataSet[bindingAdapterPosition]

        override fun onClick(view: View) {
            if (pickMode) {
                togglePickSelection(genre, bindingAdapterPosition)
            } else {
                callback?.genreClick(genre)
            }
        }

        override fun onLongClick(view: View): Boolean {
            if (!pickMode) return super.onLongClick(view)
            togglePickSelection(genre, bindingAdapterPosition)
            return true
        }

        init {
            play?.hide()
            menu?.hide()
        }
    }
}
