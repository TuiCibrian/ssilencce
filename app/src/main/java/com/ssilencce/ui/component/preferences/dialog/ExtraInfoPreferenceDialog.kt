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

package com.ssilencce.ui.component.preferences.dialog

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.os.BundleCompat
import com.ssilencce.R
import com.ssilencce.core.model.player.MetadataField
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.Preferences
import com.ssilencce.util.WIDGET_THIRD_LINE_CONTENT

/**
 * Editor for the ordered extra-info fields of Now Playing or the widget third line. The checklist
 * is Compose content so it scrolls inside the shared sheet; the earlier embedded RecyclerView lost
 * vertical drags to the sheet gesture in the Compose/View pointer interop. The reset action is kept.
 */
class ExtraInfoPreferenceDialog : AuroraSheetDialogFragment() {
    private var latestContent: List<MetadataField> = emptyList()
    private var initialContent: List<MetadataField> = emptyList()
    private var defaultContent: List<MetadataField> = emptyList()
    private var title: String = ""
    private var preferenceKey: String = ""

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val arguments = requireArguments()
        title = requireNotNull(arguments.getString(TITLE))
        preferenceKey = requireNotNull(arguments.getString(PREFERENCE_KEY))
        defaultContent =
            requireNotNull(
                BundleCompat.getParcelableArrayList(arguments, DEFAULT_CONTENT, MetadataField::class.java),
            )
        initialContent =
            savedInstanceState
                ?.let { BundleCompat.getParcelableArrayList(it, SAVED_KEY, MetadataField::class.java) }
                ?: Preferences.getExtraInfoContent(preferenceKey, defaultContent)
        latestContent = initialContent
    }

    @Composable
    override fun SheetContent() {
        val fields = remember { initialContent.toMutableStateList() }
        SideEffect { latestContent = fields.toList() }

        PreferenceSheetScaffold(
            title = title,
            onDone = {
                Preferences.setExtraInfoContent(preferenceKey, fields.toList())
                dismissAllowingStateLoss()
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        fields.clear()
                        fields.addAll(defaultContent)
                    },
                ) {
                    Text(stringResource(R.string.reset_action))
                }
            }
            fields.forEachIndexed { index, field ->
                PreferenceReorderRow(
                    label = stringResource(field.content.displayNameRes),
                    checked = field.isEnabled,
                    onCheckedChange = { checked -> fields[index] = MetadataField(field.content, checked) },
                    canMoveUp = index > 0,
                    canMoveDown = index < fields.lastIndex,
                    onMoveUp = { fields.add(index - 1, fields.removeAt(index)) },
                    onMoveDown = { fields.add(index + 1, fields.removeAt(index)) },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(SAVED_KEY, ArrayList(latestContent))
    }

    companion object {
        private const val TITLE = "Dialog.title"
        private const val PREFERENCE_KEY = "Preference.key"
        private const val DEFAULT_CONTENT = "Preference.default"
        private const val SAVED_KEY = "SavedKey.list"

        fun nowPlaying(context: Context) =
            create(
                title = context.getString(R.string.select_extra_info_title),
                preferenceKey = NOW_PLAYING_EXTRA_INFO,
                defaultContent = Preferences.getDefaultNowPlayingInfo(),
            )

        fun appWidgets(context: Context) =
            create(
                title = context.getString(R.string.widget_third_line_title),
                preferenceKey = WIDGET_THIRD_LINE_CONTENT,
                defaultContent = Preferences.getDefaultWidgetInfo(),
            )

        private fun create(
            title: String,
            preferenceKey: String,
            defaultContent: List<MetadataField>,
        ) = ExtraInfoPreferenceDialog().withArgs {
            putString(TITLE, title)
            putString(PREFERENCE_KEY, preferenceKey)
            putParcelableArrayList(DEFAULT_CONTENT, ArrayList(defaultContent))
        }
    }
}
