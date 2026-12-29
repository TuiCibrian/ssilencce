/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.lyrics.ai

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.ssilencce.data.local.lyrics.ai.AiCredentialStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettingsStore
import com.ssilencce.data.remote.ai.AiConnectionTester
import com.ssilencce.extensions.materialSharedAxis
import com.ssilencce.ui.theme.SsilencceTheme
import org.koin.android.ext.android.inject

/**
 * Hosts [AiLyricsSettingsScreen]. Compose handles the form; this fragment owns the controller
 * lifetime, disables autofill for the screen and keeps FLAG_SECURE while a key field is focused.
 */
class AiLyricsSettingsFragment : Fragment() {
    private val settingsStore: AiLyricsSettingsStore by inject()
    private val credentialStore: AiCredentialStore by inject()
    private val connectionTester: AiConnectionTester by inject()

    private val controller: AiLyricsSettingsController by lazy {
        AiLyricsSettingsController(
            settingsStore = settingsStore,
            credentialStore = credentialStore,
            connectionTester = connectionTester,
        )
    }

    private var keyFieldFocused = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    AiLyricsSettingsScreen(
                        controller = controller,
                        onKeyFieldFocusChange = ::onKeyFieldFocusChange,
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        materialSharedAxis(view)
    }

    override fun onResume() {
        super.onResume()
        applySecureFlag()
    }

    override fun onStop() {
        super.onStop()
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    override fun onDestroyView() {
        keyFieldFocused = false
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onDestroyView()
    }

    override fun onDestroy() {
        controller.close()
        super.onDestroy()
    }

    private fun onKeyFieldFocusChange(focused: Boolean) {
        if (keyFieldFocused == focused) return
        keyFieldFocused = focused
        applySecureFlag()
    }

    private fun applySecureFlag() {
        val window = activity?.window ?: return
        if (keyFieldFocused) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
