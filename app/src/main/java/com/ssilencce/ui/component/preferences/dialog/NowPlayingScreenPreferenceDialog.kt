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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.ssilencce.R
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.databinding.PreferenceDialogNowPlayingScreenItemBinding
import com.ssilencce.extensions.dp
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.Preferences

/**
 * Now Playing screen preview. The shared Aurora sheet hosts the same ViewPager preview; the two
 * former spinner selections are shared centred choice modals now. Color scheme and transition
 * still persist immediately, and the screen style persists when Done is pressed.
 */
class NowPlayingScreenPreferenceDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        val context = LocalContext.current
        var position by remember { mutableIntStateOf(Preferences.nowPlayingScreen.ordinal) }
        val currentScreen = NowPlayingScreen.entries[position]
        val aurora = Preferences.isAuroraAppearance
        val supportedSchemes = currentScreen.supportedColorSchemes
        val supportedTransitions = currentScreen.supportedTransitions
        var selectedScheme by remember(currentScreen) {
            mutableStateOf(Preferences.getNowPlayingColorSchemeMode(currentScreen))
        }
        var selectedTransition by remember(currentScreen) {
            mutableStateOf(Preferences.getNowPlayingTransition(currentScreen))
        }
        var showSchemePicker by remember { mutableStateOf(false) }
        var showTransitionPicker by remember { mutableStateOf(false) }

        PreferenceSheetScaffold(
            title = stringResource(R.string.now_playing_screen_title),
            onDone = {
                Preferences.nowPlayingScreen = NowPlayingScreen.entries[position]
                dismissAllowingStateLoss()
            },
        ) {
            AndroidView(
                factory = { viewContext ->
                    ViewPager(viewContext).apply {
                        id = R.id.now_playing_screen_view_pager
                        clipToPadding = false
                        setPadding(
                            56.dp(resources),
                            0,
                            56.dp(resources),
                            0,
                        )
                        pageMargin = 32.dp(resources)
                        adapter = NowPlayingScreenAdapter(context)
                        currentItem = position
                        addOnPageChangeListener(
                            object : ViewPager.OnPageChangeListener {
                                override fun onPageScrolled(
                                    position: Int,
                                    positionOffset: Float,
                                    positionOffsetPixels: Int,
                                ) {}

                                override fun onPageSelected(newPosition: Int) {
                                    position = newPosition
                                }

                                override fun onPageScrollStateChanged(state: Int) {}
                            },
                        )
                    }
                },
                update = { pager ->
                    if (pager.currentItem != position) {
                        pager.currentItem = position
                    }
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp),
            )

            AuroraActionRow(
                label = stringResource(R.string.player_color_scheme_title),
                summary =
                    if (aurora) {
                        stringResource(R.string.aurora_saved_player_colors)
                    } else {
                        stringResource(selectedScheme.titleRes)
                    },
                enabled = !aurora && supportedSchemes.size > 1,
                showChevron = !aurora && supportedSchemes.size > 1,
                onClick = { showSchemePicker = true },
            )
            AuroraActionRow(
                label = stringResource(R.string.player_transition_title),
                summary = stringResource(selectedTransition.nameRes),
                enabled = supportedTransitions.size > 1,
                showChevron = supportedTransitions.size > 1,
                onClick = { showTransitionPicker = true },
            )
        }

        if (showSchemePicker) {
            ChoiceModal(
                title = stringResource(R.string.player_color_scheme_title),
                options =
                    supportedSchemes.map { scheme ->
                        AuroraChoiceOption(
                            key = scheme.name,
                            label = stringResource(scheme.titleRes),
                            summary = stringResource(scheme.descriptionRes),
                        )
                    },
                selectedKeys = setOf(selectedScheme.name),
                onDismissRequest = { showSchemePicker = false },
                dismissLabel = stringResource(R.string.close_action),
                onSelect = { option ->
                    supportedSchemes.firstOrNull { it.name == option.key }?.let { scheme ->
                        selectedScheme = scheme
                        Preferences.setNowPlayingColorSchemeMode(currentScreen, scheme)
                    }
                    showSchemePicker = false
                },
            )
        }

        if (showTransitionPicker) {
            ChoiceModal(
                title = stringResource(R.string.player_transition_title),
                options =
                    supportedTransitions.map { transition ->
                        AuroraChoiceOption(
                            key = transition.name,
                            label = stringResource(transition.nameRes),
                        )
                    },
                selectedKeys = setOf(selectedTransition.name),
                onDismissRequest = { showTransitionPicker = false },
                dismissLabel = stringResource(R.string.close_action),
                onSelect = { option ->
                    supportedTransitions.firstOrNull { it.name == option.key }?.let { transition ->
                        selectedTransition = transition
                        Preferences.setNowPlayingTransition(currentScreen, transition)
                    }
                    showTransitionPicker = false
                },
            )
        }
    }

    private class NowPlayingScreenAdapter(
        private val context: Context,
    ) : PagerAdapter() {
        override fun instantiateItem(
            collection: ViewGroup,
            position: Int,
        ): Any {
            val nowPlayingScreen = NowPlayingScreen.entries[position]
            val inflater = LayoutInflater.from(collection.context)

            val binding = PreferenceDialogNowPlayingScreenItemBinding.inflate(inflater)
            collection.addView(binding.root)

            binding.image.setImageResource(nowPlayingScreen.drawableResId)
            return binding.root
        }

        override fun destroyItem(
            collection: ViewGroup,
            position: Int,
            view: Any,
        ) {
            collection.removeView(view as View)
        }

        override fun getCount(): Int = NowPlayingScreen.entries.size

        override fun isViewFromObject(
            view: View,
            `object`: Any,
        ): Boolean = view === `object`

        override fun getPageTitle(position: Int): CharSequence = context.getString(NowPlayingScreen.entries[position].titleRes)
    }
}
