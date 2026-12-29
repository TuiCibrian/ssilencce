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

package com.ssilencce.ui.screen.tageditor

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.coil.DEFAULT_SONG_IMAGE
import com.ssilencce.core.model.tag.CustomTagOperation
import com.ssilencce.data.local.MetadataReader
import com.ssilencce.data.local.toBitmap
import com.ssilencce.data.remote.musicbrainz.model.MusicBrainzRecording
import com.ssilencce.databinding.TagEditorSongFieldBinding
import com.ssilencce.extensions.resources.getResized
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.webSearch
import com.ssilencce.ui.component.base.AbsTagEditorActivity
import com.ssilencce.ui.component.views.getPlaceholderDrawable
import com.ssilencce.ui.dialogs.ComposeChoiceDialogFragment
import com.ssilencce.ui.theme.SsilencceTheme
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class SongTagEditorActivity : AbsTagEditorActivity() {
    override val viewModel by viewModel<TagEditorViewModel> {
        parametersOf(getEditTarget())
    }

    override val placeholderDrawable: Drawable by lazy {
        getPlaceholderDrawable(DEFAULT_SONG_IMAGE)
    }

    private var _songBinding: TagEditorSongFieldBinding? = null
    private val songBinding get() = _songBinding!!
    private var pendingRecordings: List<MusicBrainzRecording> = emptyList()
    private val customTagRows = mutableStateListOf<SingleCustomTagRow>()
    private var customTagNextId = 1L
    private var customTagsInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportFragmentManager.setFragmentResultListener(MUSICBRAINZ_SEARCH_REQUEST_KEY, this) { _, result ->
            val title = result.getString(MusicBrainzSearchDialogFragment.RESULT_TITLE)
            val artist = result.getString(MusicBrainzSearchDialogFragment.RESULT_ARTIST)
            if (!title.isNullOrBlank() && !artist.isNullOrBlank()) {
                searchMusicBrainz(title, artist)
            }
        }
        supportFragmentManager.setFragmentResultListener(RECORDING_REQUEST_KEY, this) { _, result ->
            val index = result.getInt(ComposeChoiceDialogFragment.RESULT_SELECTED_INDEX, -1)
            pendingRecordings.getOrNull(index)?.let { selectedRecording ->
                viewModel.fetchMusicBrainzRecordingDetails(selectedRecording).observe(this) { tagResult ->
                    if (tagResult != null) {
                        applyMusicBrainzTags(tagResult)
                    }
                }
            }
        }
        viewModel.artworkResult.observe(this) { picture ->
            setImageBitmap(picture?.toBitmap()?.getResized(1080))
        }
        viewModel.tagResult.observe(this) { tagResult ->
            songBinding.title.setText(tagResult.title)
            songBinding.album.setText(tagResult.album)
            songBinding.artist.setText(tagResult.artist)
            songBinding.albumArtist.setText(tagResult.albumArtist)
            songBinding.composer.setText(tagResult.composer)
            songBinding.conductor.setText(tagResult.conductor)
            songBinding.publisher.setText(tagResult.publisher)
            songBinding.genre.setText(tagResult.genre)
            songBinding.year.setText(tagResult.year)
            songBinding.trackNumber.setText(tagResult.trackNumber)
            songBinding.trackTotal.setText(tagResult.trackTotal)
            songBinding.discNumber.setText(tagResult.discNumber)
            songBinding.discTotal.setText(tagResult.discTotal)
            songBinding.lyrics.setText(tagResult.lyrics)
            songBinding.lyricist.setText(tagResult.lyricist)
            songBinding.arranger.setText(tagResult.arranger)
            songBinding.comment.setText(tagResult.comment)
            if (!customTagsInitialized) {
                customTagsInitialized = true
                val rows = singleCustomTagRowsFrom(tagResult.customTags)
                customTagRows.clear()
                customTagRows.addAll(rows)
                customTagNextId = (rows.maxOfOrNull { it.id } ?: 0L) + 1L
            }
        }
        viewModel.loadContent()
    }

    override fun onWrapFieldViews(
        inflater: LayoutInflater,
        parent: ViewGroup,
    ) {
        _songBinding =
            TagEditorSongFieldBinding.inflate(inflater, parent, true).apply {
                genreTextInputLayout.setEndIconOnClickListener {
                    selectDefaultGenre()
                }
            }
        val composeView =
            ComposeView(parent.context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SsilencceTheme {
                        val rows = customTagRows.toList()
                        val errors = remember(rows) { validateSingleCustomTagRows(rows) }
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CustomTagsHeader(
                                emptyText =
                                    if (rows.isEmpty()) {
                                        stringResource(R.string.custom_tags_empty_single)
                                    } else {
                                        null
                                    },
                                onAdd = {
                                    customTagRows.add(
                                        SingleCustomTagRow(
                                            id = customTagNextId++,
                                            name = "",
                                            value = "",
                                        ),
                                    )
                                },
                            )
                            rows.forEach { row ->
                                key(row.id) {
                                    val error = errors[row.id]
                                    val nameError =
                                        if (error != null && error.isNameError()) {
                                            stringResource(error.messageRes)
                                        } else {
                                            null
                                        }
                                    val valueError =
                                        if (error != null && !error.isNameError()) {
                                            stringResource(error.messageRes)
                                        } else {
                                            null
                                        }
                                    CustomTagEditorCard(
                                        name = row.name,
                                        value = row.value,
                                        onNameChange = { newName ->
                                            val index = customTagRows.indexOfFirst { it.id == row.id }
                                            if (index >= 0) {
                                                customTagRows[index] = customTagRows[index].copy(name = newName)
                                            }
                                        },
                                        onValueChange = { newValue ->
                                            val index = customTagRows.indexOfFirst { it.id == row.id }
                                            if (index >= 0) {
                                                customTagRows[index] = customTagRows[index].copy(value = newValue)
                                            }
                                        },
                                        nameError = nameError,
                                        valueError = valueError,
                                        removed = row.removed,
                                        onRemove = {
                                            val index = customTagRows.indexOfFirst { it.id == row.id }
                                            if (index >= 0) {
                                                val current = customTagRows[index]
                                                if (current.originalName == null) {
                                                    customTagRows.removeAt(index)
                                                } else {
                                                    customTagRows[index] = current.copy(removed = true)
                                                }
                                            }
                                        },
                                        onRestore = {
                                            val index = customTagRows.indexOfFirst { it.id == row.id }
                                            if (index >= 0) {
                                                customTagRows[index] = customTagRows[index].copy(removed = false)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        parent.addView(
            composeView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )
    }

    override fun save() {
        if (validateSingleCustomTagRows(customTagRows.toList()).isNotEmpty()) {
            showToast(R.string.custom_tags_fix_errors)
            return
        }
        super.save()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_song_tag_editor, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_auto_fill) {
            showMusicBrainzSearchDialog()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showMusicBrainzSearchDialog() {
        MusicBrainzSearchDialogFragment.show(
            manager = supportFragmentManager,
            title =
                songBinding.title.text
                    ?.toString()
                    .orEmpty(),
            artist =
                songBinding.artist.text
                    ?.toString()
                    .orEmpty(),
            requestKey = MUSICBRAINZ_SEARCH_REQUEST_KEY,
        )
    }

    private fun searchMusicBrainz(
        title: String,
        artist: String,
    ) {
        showToast(R.string.searching)
        viewModel.fetchMusicBrainzTags(title, artist).observe(this) { response ->
            if (response == null || response.recordings.isEmpty()) {
                showToast(R.string.musicbrainz_no_results)
                return@observe
            }
            showRecordingSelectionDialog(response.recordings)
        }
    }

    private fun showRecordingSelectionDialog(recordings: List<MusicBrainzRecording>) {
        pendingRecordings = recordings
        val titles =
            recordings.map { recording ->
                val artist = recording.artistCredit.joinToString("; ") { it.name }
                val release = recording.releases.firstOrNull()?.title ?: getString(R.string.unknown_album)
                "$artist - ${recording.title} ($release)"
            }
        ComposeChoiceDialogFragment
            .newInstance(
                title = getString(R.string.musicbrainz_select_recording),
                options = titles,
                selectedIndex = -1,
                resultKey = RECORDING_REQUEST_KEY,
            ).show(supportFragmentManager, "MUSICBRAINZ_RECORDINGS")
    }

    private fun applyMusicBrainzTags(mbContent: Pair<String?, TagEditorResult>) {
        val (imageUrl, tags) = mbContent
        if (imageUrl != null) loadImageFromUrl(imageUrl)
        if (tags.title != null) songBinding.title.setText(tags.title)
        if (tags.artist != null) songBinding.artist.setText(tags.artist)
        if (tags.album != null) songBinding.album.setText(tags.album)
        if (tags.albumArtist != null) songBinding.albumArtist.setText(tags.albumArtist)
        if (tags.composer != null) songBinding.composer.setText(tags.composer)
        if (tags.genre != null) songBinding.genre.setText(tags.genre)
        if (tags.year != null) songBinding.year.setText(tags.year)
        if (tags.trackNumber != null) songBinding.trackNumber.setText(tags.trackNumber)
        if (tags.trackTotal != null) songBinding.trackTotal.setText(tags.trackTotal)
        if (tags.discNumber != null) songBinding.discNumber.setText(tags.discNumber)
        if (tags.discTotal != null) songBinding.discTotal.setText(tags.discTotal)
        if (tags.lyricist != null) songBinding.lyricist.setText(tags.lyricist)
        if (tags.comment != null) songBinding.comment.setText(tags.comment)
    }

    override fun onDefaultGenreSelection(genre: String) {
        val genreContent = songBinding.genre.text?.toString()
        if (!genreContent.isNullOrBlank()) {
            songBinding.genre.setText(String.format("%s;%s", genreContent, genre))
        } else {
            songBinding.genre.setText(genre)
        }
    }

    override fun downloadOnlineImage() {
        val songTitleStr = songBinding.title.text?.toString()
        var albumArtistNameStr = songBinding.albumArtist.text?.toString()
        if (albumArtistNameStr.isNullOrBlank()) {
            albumArtistNameStr = songBinding.artist.text?.toString()
        }
        if (songTitleStr.isNullOrBlank() || albumArtistNameStr.isNullOrBlank()) {
            showToast(resources.getString(R.string.album_or_artist_empty))
            return
        }
        viewModel.getTrackInfo(albumArtistNameStr, songTitleStr).observe(this) { deezerTrack ->
            if (deezerTrack != null) {
                val url = deezerTrack.imageUrl
                if (!url.isNullOrEmpty()) {
                    loadImageFromUrl(url)
                } else {
                    showToast(R.string.could_not_download_album_cover)
                }
            } else {
                showToast(R.string.could_not_download_album_cover)
            }
        }
    }

    override fun searchOnlineImage() {
        webSearch(songBinding.title.text.toString(), songBinding.artist.text.toString())
    }

    override fun restoreImage() {
        viewModel.loadArtwork()
    }

    override val propertyMap: Map<String, String?>
        get() {
            val map =
                hashMapOf(
                    MetadataReader.TITLE to songBinding.title.text?.toString(),
                    MetadataReader.ALBUM to songBinding.album.text?.toString(),
                    MetadataReader.ARTIST to songBinding.artist.text?.toString(),
                    MetadataReader.ALBUM_ARTIST to songBinding.albumArtist.text?.toString(),
                    MetadataReader.COMPOSER to songBinding.composer.text?.toString(),
                    MetadataReader.PRODUCER to songBinding.conductor.text?.toString(),
                    MetadataReader.COPYRIGHT to songBinding.publisher.text?.toString(),
                    MetadataReader.GENRE to songBinding.genre.text?.toString(),
                    MetadataReader.YEAR to songBinding.year.text?.toString(),
                    MetadataReader.TRACK_NUMBER to songBinding.trackNumber.text?.toString(),
                    MetadataReader.TRACK_TOTAL to songBinding.trackTotal.text?.toString(),
                    MetadataReader.DISC_NUMBER to songBinding.discNumber.text?.toString(),
                    MetadataReader.DISC_TOTAL to songBinding.discTotal.text?.toString(),
                    MetadataReader.LYRICS to songBinding.lyrics.text?.toString(),
                    MetadataReader.LYRICIST to songBinding.lyricist.text?.toString(),
                    MetadataReader.ARRANGER to songBinding.arranger.text?.toString(),
                    MetadataReader.COMMENT to songBinding.comment.text?.toString(),
                )
            singleCustomTagOperations(customTagRows.toList()).forEach { (name, operation) ->
                when (operation) {
                    is CustomTagOperation.Set -> map[name] = operation.value
                    CustomTagOperation.Clear -> map[name] = null
                }
            }
            return map
        }

    override fun customTagOperations(): Map<String, CustomTagOperation> = singleCustomTagOperations(customTagRows.toList())

    override fun onDestroy() {
        super.onDestroy()
        _songBinding = null
    }

    private companion object {
        const val MUSICBRAINZ_SEARCH_REQUEST_KEY = "musicbrainz_search"
        const val RECORDING_REQUEST_KEY = "musicbrainz_recording"
    }
}
