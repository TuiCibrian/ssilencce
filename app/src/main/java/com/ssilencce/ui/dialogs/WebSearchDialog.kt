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

package com.ssilencce.ui.dialogs

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.os.BundleCompat
import androidx.fragment.app.DialogFragment
import com.ssilencce.R
import com.ssilencce.core.model.WebSearchEngine
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.EXTRA_SONG
import com.ssilencce.extensions.media.searchQuery
import com.ssilencce.extensions.openWeb
import com.ssilencce.extensions.toChooser
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment

/** Small action list of the available web-search engines. */
class WebSearchDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val song = BundleCompat.getParcelable(requireArguments(), EXTRA_SONG, Song::class.java) ?: return
        val engines = WebSearchEngine.entries
        AuroraModal(
            title = stringResource(R.string.where_do_you_want_to_search),
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { dismissAllowingStateLoss() },
        ) {
            engines.forEach { engine ->
                AuroraActionRow(
                    label = stringResource(engine.nameRes),
                    onClick = {
                        dismissAllowingStateLoss()
                        startActivity(
                            song.searchQuery(engine).openWeb().toChooser(getString(R.string.web_search)),
                        )
                    },
                )
            }
        }
    }

    companion object {
        fun create(song: Song): DialogFragment =
            WebSearchDialog().withArgs {
                putParcelable(EXTRA_SONG, song)
            }
    }
}
