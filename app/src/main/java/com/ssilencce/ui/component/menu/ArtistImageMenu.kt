package com.ssilencce.ui.component.menu

import android.view.Menu
import com.ssilencce.R
import com.ssilencce.coil.CustomArtistImageManager
import com.ssilencce.data.model.Artist
import org.koin.core.context.GlobalContext

/** Shared visibility rules for the custom artist image actions in artist menus. */
object ArtistImageMenu {
    fun prepare(
        menu: Menu,
        artist: Artist?,
    ) {
        val target =
            artist?.takeIf {
                it.id != Artist.empty.id &&
                    !it.isComposer &&
                    it.name.isNotBlank() &&
                    it.name != "-" &&
                    it.songs.isNotEmpty()
            }
        menu.findItem(R.id.action_set_artist_image)?.isVisible = target != null
        val hasCustomImage =
            target != null &&
                runCatching {
                    GlobalContext.getOrNull()?.get<CustomArtistImageManager>()?.hasCustomImage(target.id, target.name)
                }.getOrNull() == true
        menu.findItem(R.id.action_reset_artist_image)?.isVisible = hasCustomImage
    }

    fun hide(menu: Menu) {
        menu.findItem(R.id.action_set_artist_image)?.isVisible = false
        menu.findItem(R.id.action_reset_artist_image)?.isVisible = false
    }
}
