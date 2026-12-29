package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.action.QuickAccessAction
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.Preferences

/**
 * Settings sheet to enable, disable and reorder the Now Playing quick-access row.
 */
class QuickAccessPreferenceDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        QuickAccessScreen(onClose = { dismissAllowingStateLoss() })
    }
}

@Composable
private fun QuickAccessScreen(onClose: () -> Unit) {
    var selected by remember { mutableStateOf(Preferences.quickAccessActions) }

    fun persist(next: List<QuickAccessAction>) {
        selected = next
        Preferences.quickAccessActions = next
    }

    PreferenceSheetScaffold(
        title = stringResource(R.string.quick_access_actions_title),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.quick_access_actions_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        val ordered = selected + QuickAccessAction.entries.filter { it !in selected }
        ordered.forEach { action ->
            val index = selected.indexOf(action)
            val isSelected = index >= 0
            PreferenceReorderRow(
                label = stringResource(action.titleRes),
                checked = isSelected,
                iconRes = action.iconRes,
                onCheckedChange = { checked ->
                    if (checked) {
                        persist(selected + action)
                    } else {
                        persist(selected - action)
                    }
                },
                canMoveUp = isSelected && index > 0,
                canMoveDown = isSelected && index < selected.lastIndex,
                onMoveUp = {
                    persist(selected.toMutableList().apply { add(index - 1, removeAt(index)) })
                },
                onMoveDown = {
                    persist(selected.toMutableList().apply { add(index + 1, removeAt(index)) })
                },
                showReorder = isSelected,
            )
        }
    }
}
