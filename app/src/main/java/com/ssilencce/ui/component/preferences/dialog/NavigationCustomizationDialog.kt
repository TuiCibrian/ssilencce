package com.ssilencce.ui.component.preferences.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ssilencce.R
import com.ssilencce.core.model.navigation.NavigationCustomizationGroup
import com.ssilencce.core.model.navigation.NavigationCustomizationItem
import com.ssilencce.core.model.navigation.NavigationCustomizationPage
import com.ssilencce.core.model.navigation.NavigationCustomizationState
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.Preferences

/**
 * Settings dialog to enable, disable and reorder the primary navigation entries.
 * [NavigationCustomizationPage] groups the Aurora top bar, the Aurora library drawer and the
 * legacy bottom navigation into one editor each. Changes are persisted immediately.
 */
class NavigationCustomizationDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val page =
            arguments
                ?.getString(ARG_PAGE)
                ?.let { name -> NavigationCustomizationPage.entries.firstOrNull { it.name == name } }
                ?: NavigationCustomizationPage.AuroraBar
        return MaterialAlertDialogBuilder(requireContext())
            .setView(
                ComposeView(requireContext()).apply {
                    setViewCompositionStrategy(
                        ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed,
                    )
                    setContent {
                        SsilencceTheme {
                            NavigationCustomizationScreen(
                                page = page,
                                onClose = { dismissAllowingStateLoss() },
                            )
                        }
                    }
                },
            ).create()
    }

    companion object {
        const val TAG = "NAVIGATION_CUSTOMIZATION"
        private const val ARG_PAGE = "page"

        fun newInstance(page: NavigationCustomizationPage): NavigationCustomizationDialog =
            NavigationCustomizationDialog().apply {
                arguments = Bundle().apply { putString(ARG_PAGE, page.name) }
            }
    }
}

@Composable
private fun NavigationCustomizationScreen(
    page: NavigationCustomizationPage,
    onClose: () -> Unit,
) {
    var states by remember {
        mutableStateOf(page.groups.associateWith { group -> Preferences.navigationCustomization(group) })
    }
    val maxHeight =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp() * 0.85f
        }

    fun persist(
        group: NavigationCustomizationGroup,
        next: NavigationCustomizationState,
    ) {
        states = states + (group to next)
        Preferences.setNavigationCustomization(group, next)
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            modifier =
                Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(page.titleRes),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.navigation_customization_description),
                modifier = Modifier.padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )

            page.groups.forEachIndexed { groupIndex, group ->
                val state = states[group] ?: Preferences.navigationCustomization(group)
                val available = group.items.filter { it.isAvailable }
                val ordered = state.orderedItems(available)

                if (groupIndex > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                Text(
                    text = stringResource(group.titleRes),
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (group.maxVisible != Int.MAX_VALUE) {
                    Text(
                        text = stringResource(R.string.navigation_customization_max_visible, group.maxVisible),
                        modifier = Modifier.padding(bottom = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                ordered.forEachIndexed { index, item ->
                    val enabled = state.isEnabled(item.key)
                    NavigationCustomizationRow(
                        item = item,
                        enabled = enabled,
                        canMoveUp = index > 0,
                        canMoveDown = index < ordered.lastIndex,
                        onToggle = { checked ->
                            val current = Preferences.navigationCustomization(group)
                            val currentVisible = available.count { current.isEnabled(it.key) }
                            val canChange =
                                if (checked) {
                                    currentVisible < group.maxVisible
                                } else {
                                    currentVisible > 1
                                }
                            if (canChange) persist(group, current.withEnabled(item.key, checked))
                        },
                        onMoveUp = { persist(group, state.moved(item.key, -1)) },
                        onMoveDown = { persist(group, state.moved(item.key, 1)) },
                    )
                }
            }

            TextButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    }
}

@Composable
private fun NavigationCustomizationRow(
    item: NavigationCustomizationItem,
    enabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    role = Role.Checkbox,
                    onValueChange = onToggle,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = enabled, onCheckedChange = null)
        Icon(
            painter = painterResource(item.iconRes),
            contentDescription = null,
            modifier = Modifier.padding(start = 8.dp).size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(item.titleRes),
            modifier = Modifier.weight(1f).padding(start = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        IconButton(
            enabled = canMoveUp,
            onClick = onMoveUp,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_up_24dp),
                contentDescription = stringResource(R.string.quick_access_move_up),
            )
        }
        IconButton(
            enabled = canMoveDown,
            onClick = onMoveDown,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_down_24dp),
                contentDescription = stringResource(R.string.quick_access_move_down),
            )
        }
    }
}

private fun NavigationCustomizationState.orderedItems(
    available: List<NavigationCustomizationItem>,
): List<NavigationCustomizationItem> {
    val ordered = order.mapNotNull { key -> available.firstOrNull { it.key == key } }
    val missing = available.filterNot { item -> ordered.any { it.key == item.key } }
    return (ordered + missing).ifEmpty { available }
}
