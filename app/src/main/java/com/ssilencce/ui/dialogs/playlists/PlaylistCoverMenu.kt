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

package com.ssilencce.ui.dialogs.playlists

import android.view.Menu
import android.view.View
import androidx.appcompat.widget.PopupMenu
import com.ssilencce.R

/** Shared cover actions for the create/edit playlist dialogs. */
object PlaylistCoverMenu {
    private const val ITEM_CHOOSE_IMAGE = 1
    private const val ITEM_USE_ALBUM_COVER = 2
    private const val ITEM_REMOVE_COVER = 3

    fun show(
        anchor: View,
        hasCustomImage: Boolean,
        onChooseImage: () -> Unit,
        onUseAlbumCover: () -> Unit,
        onRemoveCover: () -> Unit,
    ) {
        val popup = PopupMenu(anchor.context, anchor)
        popup.menu.add(Menu.NONE, ITEM_CHOOSE_IMAGE, 0, R.string.choose_cover_image)
        popup.menu.add(Menu.NONE, ITEM_USE_ALBUM_COVER, 1, R.string.use_album_cover)
        if (hasCustomImage) {
            popup.menu.add(Menu.NONE, ITEM_REMOVE_COVER, 2, R.string.remove_cover)
        }
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                ITEM_CHOOSE_IMAGE -> onChooseImage()
                ITEM_USE_ALBUM_COVER -> onUseAlbumCover()
                ITEM_REMOVE_COVER -> onRemoveCover()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        popup.show()
    }
}
