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

package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.Preferences

/**
 * Settings > Lyrics sheet for managing the favorite translation languages that are pinned first
 * in the translation language picker. Changes persist immediately.
 */
class LyricsFavoriteLanguagesDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        LyricsFavoriteLanguagesScreen(onClose = { dismissAllowingStateLoss() })
    }

    companion object {
        const val TAG = "LyricsFavoriteLanguagesDialog"
    }
}

@Composable
private fun LyricsFavoriteLanguagesScreen(onClose: () -> Unit) {
    var favorites by remember { mutableStateOf(Preferences.lyricsTranslationFavoriteLanguages) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun persist(updated: List<String>) {
        Preferences.lyricsTranslationFavoriteLanguages = updated
        favorites = Preferences.lyricsTranslationFavoriteLanguages
    }

    PreferenceSheetScaffold(
        title = stringResource(R.string.lyrics_translation_favorite_languages_title),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.lyrics_translation_favorite_languages_summary),
            modifier = Modifier.padding(bottom = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        if (favorites.isEmpty()) {
            Text(
                text = stringResource(R.string.lyrics_translation_favorite_languages_empty),
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        favorites.forEachIndexed { index, code ->
            FavoriteLanguageRow(
                language = code,
                canMoveUp = index > 0,
                canMoveDown = index < favorites.lastIndex,
                onMoveUp = { persist(favorites.swapped(index, index - 1)) },
                onMoveDown = { persist(favorites.swapped(index, index + 1)) },
                onRemove = { persist(favorites - code) },
            )
        }
        val availableCount =
            remember(favorites) {
                LyricsTranslationLanguages.supported.count { it !in favorites }
            }
        if (availableCount > 0) {
            AuroraActionRow(
                label = stringResource(R.string.lyrics_translation_favorite_languages_add),
                iconRes = R.drawable.ic_add_24dp,
                showChevron = true,
                onClick = { showAddDialog = true },
            )
        }
    }

    if (showAddDialog) {
        val options =
            remember(favorites) {
                LyricsTranslationLanguages
                    .sortedByDisplayName()
                    .filter { it !in favorites }
                    .map { code ->
                        AuroraChoiceOption(
                            key = code,
                            label = LyricsTranslationLanguages.displayName(code),
                        )
                    }
            }
        ChoiceModal(
            title = stringResource(R.string.lyrics_translation_favorite_languages_pick_title),
            options = options,
            selectedKeys = emptySet(),
            onDismissRequest = { showAddDialog = false },
            dismissLabel = stringResource(R.string.action_cancel),
            onSelect = { option ->
                persist(favorites + option.key)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun FavoriteLanguageRow(
    language: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = LyricsTranslationLanguages.displayName(language),
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(enabled = canMoveUp, onClick = onMoveUp) {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_up_24dp),
                contentDescription = stringResource(R.string.quick_access_move_up),
            )
        }
        IconButton(enabled = canMoveDown, onClick = onMoveDown) {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_down_24dp),
                contentDescription = stringResource(R.string.quick_access_move_down),
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_remove_24dp),
                contentDescription = stringResource(R.string.lyrics_translation_favorite_remove),
            )
        }
    }
}

private fun List<String>.swapped(
    from: Int,
    to: Int,
): List<String> {
    if (from !in indices || to !in indices) return this
    return toMutableList().apply {
        val item = removeAt(from)
        add(to, item)
    }
}
