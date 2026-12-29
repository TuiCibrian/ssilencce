/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.tags

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.coil.CoverProvider
import com.ssilencce.core.model.library.PlayAllMode
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.displayTitle
import com.ssilencce.extensions.media.resolvedArtistName
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.AuroraIconButton
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.CollapsibleAppBarScaffold
import com.ssilencce.ui.component.compose.MediaImage
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeader
import com.ssilencce.ui.component.compose.library.LibraryPlayAllHeaderSpec
import com.ssilencce.ui.theme.AuroraDesign

@Composable
fun TagsRoute(
    viewModel: TagsViewModel,
    onBack: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenu: (Song, Int, Int) -> Unit,
    onPlayAll: (List<Song>, String, String, PlayAllMode) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TagsScreen(
        state = state,
        onBack = onBack,
        onOpenTag = viewModel::openTag,
        onOpenValue = viewModel::openValue,
        onModeSelected = viewModel::onModeSelected,
        onSongClick = onSongClick,
        onSongMenu = onSongMenu,
        onPlayAll = onPlayAll,
    )
}

@Composable
private fun TagsScreen(
    state: TagsUiState,
    onBack: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenValue: (String) -> Unit,
    onModeSelected: (PlayAllMode) -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenu: (Song, Int, Int) -> Unit,
    onPlayAll: (List<Song>, String, String, PlayAllMode) -> Unit,
) {
    BackHandler(enabled = state.level != TagsLevel.Names) { onBack() }
    val title =
        when (state.level) {
            TagsLevel.Names -> stringResource(R.string.tags_label)
            TagsLevel.Values -> state.selectedTag ?: stringResource(R.string.tags_label)
            TagsLevel.Songs -> state.selectedValue ?: state.selectedTag ?: stringResource(R.string.tags_label)
        }
    CollapsibleAppBarScaffold(
        title = title,
        onBackClick = onBack,
    ) { contentPadding ->
        when {
            state.loading && state.names.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize().padding(contentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    AuroraLoadingIndicator()
                }
            }

            state.names.isEmpty() -> {
                AuroraEmptyState(
                    title = stringResource(R.string.tags_empty_title),
                    subtitle = stringResource(R.string.tags_empty_summary),
                    iconRes = R.drawable.ic_tag_24dp,
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                )
            }

            state.level == TagsLevel.Names -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            top = contentPadding.calculateTopPadding(),
                            bottom = floatingChromeBottomPadding(),
                        ),
                ) {
                    items(state.names, key = { it.name }) { group ->
                        TagNameRow(group = group, onClick = { onOpenTag(group.name) })
                    }
                }
            }

            state.level == TagsLevel.Values -> {
                val tag = state.selectedTagGroup ?: return@CollapsibleAppBarScaffold
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            top = contentPadding.calculateTopPadding(),
                            bottom = floatingChromeBottomPadding(),
                        ),
                ) {
                    item(key = "tag-header") {
                        AuroraSectionHeader(tag.name)
                    }
                    items(tag.values, key = { it.value }) { valueGroup ->
                        TagValueRow(valueGroup = valueGroup, onClick = { onOpenValue(valueGroup.value) })
                    }
                }
            }

            else -> {
                val tag = state.selectedTag
                val value = state.selectedValue
                val songs = state.selectedValueSongs
                if (tag != null && value != null) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                top = contentPadding.calculateTopPadding(),
                                bottom = floatingChromeBottomPadding(),
                            ),
                    ) {
                        item(key = "songs-header") {
                            AuroraSectionHeader(tag)
                        }
                        item(key = "play-all") {
                            LibraryPlayAllHeader(
                                spec =
                                    LibraryPlayAllHeaderSpec(
                                        songCount = songs.size,
                                        sourceName = stringResource(R.string.tags_play_all_source, tag, value),
                                        mode = state.playAllMode,
                                        onModeSelected = onModeSelected,
                                        onPlay = { onPlayAll(songs, tag, value, state.playAllMode) },
                                    ),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        items(items = songs, key = { "${it.id}-${it.data}" }) { song ->
                            TagSongRow(
                                song = song,
                                tag = tag,
                                value = value,
                                onClick = { onSongClick(song) },
                                onMenu = { x, y -> onSongMenu(song, x, y) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagNameRow(
    group: TagNameSongs,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.tags_open_tag, group.name)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = description
                }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.tags_tag_summary, group.values.size, group.songCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TagValueRow(
    valueGroup: TagValueSongs,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.tags_open_value, valueGroup.value)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = description
                }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = valueGroup.value,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.tags_value_summary, valueGroup.songs.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TagSongRow(
    song: Song,
    tag: String,
    value: String,
    onClick: () -> Unit,
    onMenu: (Int, Int) -> Unit,
) {
    val title = song.displayTitle()
    val artist = song.resolvedArtistName()
    var coordinates by remember(song.id, song.data) { mutableStateOf<LayoutCoordinates?>(null) }
    val menuAtRow = {
        val position = coordinates?.localToWindow(Offset.Zero)
        onMenu(position?.x?.toInt() ?: 0, position?.y?.toInt() ?: 0)
    }
    val rowDescription =
        stringResource(
            R.string.tags_row_description,
            title,
            artist,
            stringResource(R.string.tags_play_all_source, tag, value),
        )
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates = it }
                .combinedClickable(
                    onClickLabel = stringResource(R.string.tags_song_open, title),
                    onLongClickLabel = stringResource(R.string.tags_song_options, title),
                    onClick = onClick,
                    onLongClick = menuAtRow,
                ).semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = rowDescription
                }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MediaImage(
            model = CoverProvider.getImageUri(CoverProvider.SONG_COVER_PATH, song.id, COVER_SIZE_PX),
            placeholderIcon = R.drawable.ic_music_note_24dp,
            modifier =
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(AuroraDesign.cornerRadius)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                listOf(artist, song.albumName)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AuroraIconButton(
            onClick = menuAtRow,
            contentDescription = stringResource(R.string.tags_song_options, title),
            iconRes = R.drawable.ic_more_vert_24dp,
            visualSize = 36.dp,
        )
    }
}

private const val COVER_SIZE_PX = 256
