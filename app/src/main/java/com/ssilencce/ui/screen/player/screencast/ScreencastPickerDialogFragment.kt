package com.ssilencce.ui.screen.player.screencast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import org.koin.android.ext.android.inject

/**
 * Screencast toggle and external-display picker. The shared modal host owns the scrim, insets
 * and Android theme; the page itself uses the shared title, switch, choice and action rows.
 */
class ScreencastPickerDialogFragment : AuroraModalDialogFragment() {
    private val screencastManager: ScreencastManager by inject()

    @Composable
    override fun ModalContent() {
        val displays by screencastManager.displays.collectAsStateWithLifecycle()
        val activeDisplayId by screencastManager.activeDisplayId.collectAsStateWithLifecycle()
        ScreencastPickerScreen(
            displays = displays,
            activeDisplayId = activeDisplayId,
            onToggle = { enabled ->
                if (enabled) {
                    if (!screencastManager.startFirstAvailable()) {
                        screencastManager.showDisplayChooser(requireActivity())
                    }
                } else {
                    screencastManager.stop()
                }
            },
            onSelectDisplay = { displayId -> screencastManager.startDisplay(displayId) },
            onFindDisplays = { screencastManager.showDisplayChooser(requireActivity()) },
            onOpenSettings = { screencastManager.openDisplaySettings(requireActivity()) },
            onClose = { dismissAllowingStateLoss() },
        )
    }

    override fun onResume() {
        super.onResume()
        screencastManager.refreshDisplays()
    }

    companion object {
        const val TAG = "ScreencastPickerDialogFragment"

        fun newInstance() = ScreencastPickerDialogFragment()
    }
}
