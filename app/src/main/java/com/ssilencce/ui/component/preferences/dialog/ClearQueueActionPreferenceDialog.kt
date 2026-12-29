package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.core.model.action.QueueClearingBehavior
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.Preferences

/**
 * Centred choice modal for the clear-queue behavior.
 *
 * @author Christians M. A. (mardous)
 */
class ClearQueueActionPreferenceDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val selected = remember { Preferences.clearQueueAction }
        ChoiceModal(
            title = stringResource(R.string.on_clear_queue_title),
            options =
                QueueClearingBehavior.entries.map { behavior ->
                    AuroraChoiceOption(
                        key = behavior.name,
                        label = stringResource(behavior.titleRes),
                        summary = stringResource(behavior.summaryRes),
                    )
                },
            selectedKeys = setOf(selected.name),
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                QueueClearingBehavior.entries
                    .firstOrNull { it.name == option.key }
                    ?.let { Preferences.clearQueueAction = it }
                dismissAllowingStateLoss()
            },
        )
    }
}
