package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.core.model.action.SongClickBehavior
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal
import com.ssilencce.util.Preferences

/** Centred choice modal for the song-row click behavior. */
class SongClickActionPreferenceDialog : AuroraModalDialogFragment() {
    @Composable
    override fun ModalContent() {
        val selected = remember { Preferences.songClickAction }
        ChoiceModal(
            title = stringResource(R.string.on_song_click_title),
            options =
                SongClickBehavior.entries.map { behavior ->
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
                SongClickBehavior.entries
                    .firstOrNull { it.name == option.key }
                    ?.let { Preferences.songClickAction = it }
                dismissAllowingStateLoss()
            },
        )
    }
}
