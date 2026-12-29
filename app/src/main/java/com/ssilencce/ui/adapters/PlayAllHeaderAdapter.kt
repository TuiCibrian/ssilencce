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

package com.ssilencce.ui.adapters

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import com.ssilencce.R
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeader
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.theme.SsilencceTheme

/**
 * RecyclerView row that hosts the library play-all header. The header itself is Compose;
 * [submit] only changes the snapshot state, so mode/song-count updates recompose in place.
 */
class PlayAllHeaderAdapter : RecyclerView.Adapter<PlayAllHeaderAdapter.ViewHolder>() {
    private val headerState = mutableStateOf<LibraryPlayAllHeaderSpec?>(null)

    fun submit(spec: LibraryPlayAllHeaderSpec?) {
        val hadHeader = headerState.value != null
        headerState.value = spec
        if (hadHeader != (spec != null)) {
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): ViewHolder {
        val composeView =
            ComposeView(parent.context).apply {
                setTag(R.id.play_all_header_view, true)
                layoutParams =
                    RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        headerState.value?.let { spec ->
                            LibraryPlayAllHeader(
                                spec = spec,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 8.dp),
                            )
                        }
                    }
                }
            }
        return ViewHolder(composeView)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
    ) {
    }

    override fun getItemCount(): Int = if (headerState.value != null) 1 else 0

    class ViewHolder(
        itemView: ComposeView,
    ) : RecyclerView.ViewHolder(itemView)
}
