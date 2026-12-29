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

package com.ssilencce.ui.screen.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import com.ssilencce.R
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.getOnBackPressedDispatcher
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.screen.edits.ImageEditorDialogFragment
import com.ssilencce.ui.theme.SsilencceTheme
import org.koin.androidx.viewmodel.ext.android.viewModel

class ProfileFragment : AbsMainActivityFragment() {
    private val profileViewModel: ProfileViewModel by viewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    ProfileScreen(
                        onBack = { getOnBackPressedDispatcher().onBackPressed() },
                        onCustomize = { findNavController().navigate(R.id.nav_profile_customize) },
                        onShareRecapPage = { page ->
                            ImageEditorDialogFragment.show(
                                fragmentManager = childFragmentManager,
                                song = Song.emptySong,
                                allLines = emptyList(),
                                selectedLines = emptyList(),
                                initialEdit = recapPageEdit(page),
                            )
                        },
                        viewModel = profileViewModel,
                        openEditInitially = arguments?.getBoolean(ARG_PROFILE_OPEN_EDIT) == true,
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        applyWindowInsetsFromView(view)
        checkForMargins(view)
        materialSharedAxis(view)
    }

    override fun onResume() {
        super.onResume()
        view?.let { checkForMargins(it) }
    }

    override fun onArtistImageChanged() {
        profileViewModel.reload()
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
}
