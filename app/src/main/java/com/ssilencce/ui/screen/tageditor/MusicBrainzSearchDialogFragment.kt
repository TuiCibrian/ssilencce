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

package com.ssilencce.ui.screen.tageditor

import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentManager
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment

/** Two-field MusicBrainz search form, shared with the song tag editor. */
class MusicBrainzSearchDialogFragment : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        var title by rememberSaveable { mutableStateOf(arguments?.getString(ARG_TITLE).orEmpty()) }
        var artist by rememberSaveable { mutableStateOf(arguments?.getString(ARG_ARTIST).orEmpty()) }
        val requestKey = arguments?.getString(ARG_REQUEST_KEY).orEmpty()
        val valid = title.isNotBlank() && artist.isNotBlank()
        AuroraModalContent(
            title = stringResource(R.string.musicbrainz_search_title),
            onDismissRequest = { dismissAllowingStateLoss() },
            supportingText = stringResource(R.string.musicbrainz_search_message),
            dismissLabel = stringResource(R.string.action_cancel),
            confirmLabel = stringResource(R.string.search_label),
            confirmEnabled = valid,
            onDismiss = { dismissAllowingStateLoss() },
            onConfirm = {
                parentFragmentManager.setFragmentResult(
                    requestKey,
                    Bundle().apply {
                        putString(RESULT_TITLE, title.trim())
                        putString(RESULT_ARTIST, artist.trim())
                    },
                )
                dismissAllowingStateLoss()
            },
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.title)) },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(R.string.artist)) },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                )
            }
        }
    }

    companion object {
        const val RESULT_TITLE = "musicbrainz_title"
        const val RESULT_ARTIST = "musicbrainz_artist"

        private const val ARG_TITLE = "title"
        private const val ARG_ARTIST = "artist"
        private const val ARG_REQUEST_KEY = "request_key"
        private const val TAG = "MUSICBRAINZ_SEARCH"

        fun show(
            manager: FragmentManager,
            title: String,
            artist: String,
            requestKey: String,
        ) {
            if (manager.isStateSaved) return
            MusicBrainzSearchDialogFragment()
                .apply {
                    arguments =
                        Bundle().apply {
                            putString(ARG_TITLE, title)
                            putString(ARG_ARTIST, artist)
                            putString(ARG_REQUEST_KEY, requestKey)
                        }
                }.show(manager, TAG)
        }
    }
}
