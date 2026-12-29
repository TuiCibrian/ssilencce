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

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import com.ssilencce.R
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.COVER_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_LEFT_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_LONG_PRESS_ACTION
import com.ssilencce.util.COVER_RIGHT_DOUBLE_TAP_ACTION
import com.ssilencce.util.COVER_SINGLE_TAP_ACTION
import com.ssilencce.util.Preferences
import org.koin.android.ext.android.get

/**
 * Centred choice modal for the cover gesture actions. Choices apply immediately; actions already
 * assigned to another gesture of the same cover are hidden to keep the mapping exclusive.
 *
 * @author Christians M. A. (mardous)
 */
class ActionOnCoverPreferenceDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val prefKey = requireArguments().getString(EXTRA_KEY) ?: return
        val actionList =
            remember(prefKey) {
                NowPlayingAction.entries.toMutableList().apply { removeActionsForPrefKey(prefKey, this) }
            }
        val selected = getCurrentAction(prefKey)
        ChoiceModal(
            title = arguments?.getString(EXTRA_TITLE) ?: stringResource(R.string.album_cover_header),
            options =
                actionList.map { action ->
                    AuroraChoiceOption(
                        key = action.name,
                        label = stringResource(action.titleRes),
                    )
                },
            selectedKeys = setOf(selected.name),
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                val action = NowPlayingAction.entries.firstOrNull { it.name == option.key }
                if (action != null) {
                    get<SharedPreferences>().edit { putString(prefKey, action.name) }
                }
                dismissAllowingStateLoss()
            },
        )
    }

    private fun removeActionsForPrefKey(
        prefKey: String,
        actions: MutableList<NowPlayingAction>,
    ) {
        val exclusivityMap =
            mapOf(
                COVER_SINGLE_TAP_ACTION to
                    listOf(
                        Preferences.coverDoubleTapAction,
                        Preferences.coverLongPressAction,
                        Preferences.coverLeftDoubleTapAction,
                        Preferences.coverRightDoubleTapAction,
                    ),
                COVER_LONG_PRESS_ACTION to
                    listOf(
                        Preferences.coverDoubleTapAction,
                        Preferences.coverSingleTapAction,
                        Preferences.coverLeftDoubleTapAction,
                        Preferences.coverRightDoubleTapAction,
                    ),
                COVER_DOUBLE_TAP_ACTION to
                    listOf(
                        Preferences.coverLongPressAction,
                        Preferences.coverSingleTapAction,
                        Preferences.coverLeftDoubleTapAction,
                        Preferences.coverRightDoubleTapAction,
                    ),
                COVER_LEFT_DOUBLE_TAP_ACTION to
                    listOf(
                        Preferences.coverDoubleTapAction,
                        Preferences.coverLongPressAction,
                        Preferences.coverSingleTapAction,
                        Preferences.coverRightDoubleTapAction,
                    ),
                COVER_RIGHT_DOUBLE_TAP_ACTION to
                    listOf(
                        Preferences.coverDoubleTapAction,
                        Preferences.coverLongPressAction,
                        Preferences.coverSingleTapAction,
                        Preferences.coverLeftDoubleTapAction,
                    ),
            )

        exclusivityMap[prefKey]?.forEach {
            if (it != NowPlayingAction.Nothing) {
                actions.remove(it)
            }
        }
    }

    private fun getCurrentAction(prefKey: String) =
        when (prefKey) {
            COVER_DOUBLE_TAP_ACTION -> Preferences.coverDoubleTapAction
            COVER_LONG_PRESS_ACTION -> Preferences.coverLongPressAction
            COVER_LEFT_DOUBLE_TAP_ACTION -> Preferences.coverLeftDoubleTapAction
            COVER_RIGHT_DOUBLE_TAP_ACTION -> Preferences.coverRightDoubleTapAction
            else -> Preferences.coverSingleTapAction
        }

    companion object {
        private const val EXTRA_KEY = "extra_key"
        private const val EXTRA_TITLE = "extra_title"

        fun newInstance(
            preference: String,
            title: String,
        ): ActionOnCoverPreferenceDialog =
            ActionOnCoverPreferenceDialog().apply {
                arguments =
                    Bundle().apply {
                        putString(EXTRA_KEY, preference)
                        putString(EXTRA_TITLE, title)
                    }
            }
    }
}
