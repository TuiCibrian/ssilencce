package com.ssilencce.ui.dialogs

import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal

/**
 * Audio-focus permission prompt. It is a shared Aurora confirmation modal; the result keeps the
 * same FragmentResult contract so the playback service does not need to know the container.
 */
class AudioFocusAskDialog : AuroraModalDialogFragment() {
    val requestId: String? get() = arguments?.getString(ARG_REQUEST_ID)

    private var submitted = false

    @Composable
    override fun ModalContent() {
        ConfirmModal(
            title = stringResource(R.string.audio_focus_ask_title),
            message = stringResource(R.string.audio_focus_ask_message),
            confirmLabel = stringResource(R.string.audio_focus_ask_positive),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = { submit(true) },
            onDismissRequest = { submit(false) },
        )
    }

    override fun onCancel(dialog: DialogInterface) {
        submitResult(false)
        super.onCancel(dialog)
    }

    private fun submit(confirm: Boolean) {
        submitResult(confirm)
        dismissAllowingStateLoss()
    }

    private fun submitResult(confirm: Boolean) {
        if (submitted) return
        submitted = true
        parentFragmentManager.setFragmentResult(
            RESULT_KEY,
            Bundle().apply {
                putString(ARG_REQUEST_ID, requestId)
                putBoolean(ARG_CONFIRM, confirm)
            },
        )
    }

    companion object {
        const val TAG = "AudioFocusAsk"
        const val RESULT_KEY = "audio_focus_ask_result"
        const val ARG_REQUEST_ID = "request_id"
        const val ARG_CONFIRM = "confirm"

        fun newInstance(requestId: String) =
            AudioFocusAskDialog().apply {
                arguments = Bundle().apply { putString(ARG_REQUEST_ID, requestId) }
            }
    }
}
