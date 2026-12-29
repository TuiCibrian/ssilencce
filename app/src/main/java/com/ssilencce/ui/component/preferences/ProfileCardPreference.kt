/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.preferences

import android.content.Context
import android.util.AttributeSet
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.ssilencce.R
import com.ssilencce.ui.component.compose.profile.ProfileSettingsCard
import com.ssilencce.ui.screen.profile.ProfileHeaderViewModel
import com.ssilencce.ui.theme.SsilencceTheme

/**
 * The settings-root profile entry point. The whole card is Compose; the fragment supplies the
 * shared view model and the navigation callback before the preference list binds its rows.
 */
class ProfileCardPreference
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    ) : Preference(context, attrs, defStyleAttr) {
        var viewModel: ProfileHeaderViewModel? = null
        var onOpenProfile: ((Boolean) -> Unit)? = null

        override fun onBindViewHolder(holder: PreferenceViewHolder) {
            super.onBindViewHolder(holder)
            val composeView =
                holder.itemView as? ComposeView
                    ?: holder.itemView.findViewById(R.id.profile_card_compose) as? ComposeView
                    ?: return
            val viewModel = viewModel ?: return
            composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            composeView.setContent {
                SsilencceTheme {
                    val summary by viewModel.state.collectAsStateWithLifecycle()
                    ProfileSettingsCard(
                        summary = summary,
                        onClick = { onOpenProfile?.invoke(!summary.hasProfile) },
                    )
                }
            }
        }

        override fun onPrepareForRemoval() {
            super.onPrepareForRemoval()
            viewModel = null
            onOpenProfile = null
        }

        companion object {
            const val KEY = "profile_card"
        }
    }
