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

package com.ssilencce.ui.screen.settings

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ssilencce.R
import com.ssilencce.databinding.FragmentSettingsBinding
import com.ssilencce.extensions.applyHorizontalWindowInsets
import com.ssilencce.extensions.getOnBackPressedDispatcher
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class SettingsFragment :
    AbsMainActivityFragment(R.layout.fragment_settings),
    NavController.OnDestinationChangedListener {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private var childNavController: NavController? = null

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        with(binding.appBarLayout.toolbar) {
            setNavigationIcon(R.drawable.ic_back_24dp)
            isTitleCentered = false
            setNavigationOnClickListener {
                getOnBackPressedDispatcher().onBackPressed()
            }
            inflateMenu(R.menu.menu_settings)
            setOnMenuItemClickListener { menuItem -> onMenuItemSelected(menuItem) }
        }

        materialSharedAxis(view)
        view.applyHorizontalWindowInsets()
        if (!Preferences.isAuroraAppearance) checkForMargins(binding.contentFrame)

        val navHostFragment = childFragmentManager.findFragmentById(R.id.contentFrame) as NavHostFragment
        childNavController =
            navHostFragment.navController.apply {
                addOnDestinationChangedListener(this@SettingsFragment)
            }

        if (savedInstanceState == null && arguments?.getBoolean(ARG_OPEN_BATTERY_GUIDE, false) == true) {
            arguments?.putBoolean(ARG_OPEN_BATTERY_GUIDE, false)
            view.post { childNavController?.navigate(R.id.action_to_batteryPreferences) }
        }

        childFragmentManager.setFragmentResultListener(SettingsSearchDialog.RESULT_KEY, viewLifecycleOwner) { _, result ->
            val screen =
                result
                    .getString(SettingsSearchDialog.ARG_SCREEN)
                    ?.let { name -> SettingsScreen.entries.firstOrNull { it.name == name } }
                    ?: return@setFragmentResultListener
            openSettingsSearchResult(screen, result.getString(SettingsSearchDialog.ARG_KEY))
        }
    }

    override fun onDestinationChanged(
        controller: NavController,
        destination: NavDestination,
        arguments: Bundle?,
    ) {
        binding.appBarLayout.title = destination.label ?: getString(R.string.settings_title)
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {
        menuInflater.inflate(R.menu.menu_settings, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
        when (menuItem.itemId) {
            R.id.action_search_settings -> {
                SettingsSearchDialog().show(childFragmentManager, "SETTINGS_SEARCH")
                true
            }

            else -> {
                false
            }
        }

    private fun openSettingsSearchResult(
        screen: SettingsScreen,
        preferenceKey: String?,
    ) {
        val navController = childNavController ?: return
        if (navController.currentDestination?.id != R.id.nav_home_preferences) {
            navController.popBackStack(R.id.nav_home_preferences, false)
        }
        navController.navigate(
            screen.navAction,
            preferenceKey?.let { bundleOf(PreferenceScreenFragment.ARG_SCROLL_TO_PREFERENCE to it) },
        )
    }

    override fun onResume() {
        super.onResume()
        getOnBackPressedDispatcher().addCallback(viewLifecycleOwner, onBackPressedCallback)
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
        childNavController?.removeOnDestinationChangedListener(this)
    }

    private val onBackPressedCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (mainActivity.dismissAuroraOverlay()) return
                if (mainActivity.panelState != BottomSheetBehavior.STATE_COLLAPSED) {
                    mainActivity.collapsePanel()
                    return
                }
                if (childNavController?.popBackStack() == false) {
                    remove()
                    getOnBackPressedDispatcher().onBackPressed()
                    return
                }
            }
        }

    companion object {
        const val ARG_OPEN_BATTERY_GUIDE = "open_battery_guide"
    }
}
