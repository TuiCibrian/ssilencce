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
import androidx.core.os.bundleOf
import com.ssilencce.R
import com.ssilencce.core.model.menu.MenuCustomizationGroup
import com.ssilencce.core.model.menu.MenuCustomizationState
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.Preferences

/**
 * Settings sheet to enable, disable and reorder the actions of one entity option menu.
 * Changes are persisted as soon as a checkbox or an arrow is used.
 */
class MenuCustomizationDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        val group =
            arguments
                ?.getString(ARG_GROUP)
                ?.let { name -> MenuCustomizationGroup.entries.firstOrNull { it.name == name } }
                ?: MenuCustomizationGroup.Song
        MenuCustomizationScreen(
            group = group,
            onClose = { dismissAllowingStateLoss() },
        )
    }

    companion object {
        const val TAG = "MENU_CUSTOMIZATION"
        private const val ARG_GROUP = "group"

        fun newInstance(group: MenuCustomizationGroup): MenuCustomizationDialog =
            MenuCustomizationDialog().apply {
                arguments = bundleOf(ARG_GROUP to group.name)
            }
    }
}

@Composable
private fun MenuCustomizationScreen(
    group: MenuCustomizationGroup,
    onClose: () -> Unit,
) {
    var state by remember { mutableStateOf(Preferences.menuCustomization(group)) }

    fun persist(next: MenuCustomizationState) {
        state = next
        Preferences.setMenuCustomization(group, next)
    }

    PreferenceSheetScaffold(
        title = stringResource(group.titleRes),
        onDone = onClose,
    ) {
        Text(
            text = stringResource(R.string.menu_customization_description),
            modifier = Modifier.padding(bottom = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )

        state.order.forEachIndexed { index, key ->
            val item = group.itemByKey(key) ?: return@forEachIndexed
            PreferenceReorderRow(
                label = stringResource(item.titleRes),
                checked = state.isEnabled(key),
                onCheckedChange = { checked -> persist(state.withEnabled(key, checked)) },
                canMoveUp = index > 0,
                canMoveDown = index < state.order.lastIndex,
                onMoveUp = { persist(state.moved(key, -1)) },
                onMoveDown = { persist(state.moved(key, 1)) },
            )
        }
    }
}
