package com.ssilencce.ui.screen.player

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.fragment.app.FragmentManager
import com.ssilencce.R
import com.ssilencce.ui.component.base.applyImeSafeWindow
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.InputModalContent
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Small Compose dialog that positions playback using a `mm:ss` value. The shared input modal
 * provides the Aurora surface, IME handling and the dismiss/confirm row.
 */
class SeekToDialogFragment : AuroraModalDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    @Composable
    override fun ModalContent() {
        val duration = playerViewModel.duration
        val invalidText = stringResource(R.string.seek_to_invalid)
        InputModalContent(
            title = stringResource(R.string.seek_to_title),
            onDismissRequest = { dismissAllowingStateLoss() },
            onConfirm = { input ->
                val parsed = SeekTimeParser.parse(input) ?: return@InputModalContent
                playerViewModel.seekTo(SeekTimeParser.clamp(parsed, duration))
                dismissAllowingStateLoss()
            },
            initialValue = SeekTimeParser.format(playerViewModel.progress),
            label = stringResource(R.string.seek_to_hint),
            supportingText =
                if (duration > 0) {
                    stringResource(
                        R.string.seek_to_duration_hint,
                        SeekTimeParser.format(duration),
                    )
                } else {
                    null
                },
            validation = { input -> if (SeekTimeParser.parse(input) == null) invalidText else null },
            confirmLabel = stringResource(R.string.seek_to_confirm),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
        )
    }

    override fun onStart() {
        super.onStart()
        applyImeSafeWindow()
    }

    companion object {
        const val TAG = "SeekToDialogFragment"

        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.isStateSaved) return
            AuroraModalDialogFragment.show(fragmentManager, SeekToDialogFragment(), TAG)
        }
    }
}
