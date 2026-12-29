package com.ssilencce.ui.component.preferences.dialog

import android.graphics.Canvas
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import com.ssilencce.R
import com.ssilencce.core.model.navigation.AURORA_RIBBON_MORE_KEY
import com.ssilencce.core.model.navigation.NavigationCustomizationGroup
import com.ssilencce.core.model.navigation.NavigationCustomizationItem
import com.ssilencce.core.model.navigation.NavigationCustomizationPage
import com.ssilencce.core.model.navigation.NavigationCustomizationState
import com.ssilencce.extensions.resources.getDrawableCompat
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.Preferences

/**
 * Settings sheet to enable, disable and reorder the primary navigation entries.
 * [NavigationCustomizationPage] groups the Aurora top bar and More menu, the Aurora library drawer
 * and the legacy bottom navigation into one editor each. Changes are persisted immediately.
 */
class NavigationCustomizationDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        val page =
            arguments
                ?.getString(ARG_PAGE)
                ?.let { name -> NavigationCustomizationPage.entries.firstOrNull { it.name == name } }
                ?: NavigationCustomizationPage.AuroraBar
        NavigationCustomizationScreen(
            page = page,
            onClose = { dismissAllowingStateLoss() },
        )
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

    fun persist(
        group: NavigationCustomizationGroup,
        next: NavigationCustomizationState,
    ) {
        states = states + (group to next)
        Preferences.setNavigationCustomization(group, next)
    }

    PreferenceSheetScaffold(
        title = stringResource(page.titleRes),
        onDone = onClose,
    ) {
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
            AuroraSectionHeader(stringResource(group.titleRes))
            if (group.maxVisible != Int.MAX_VALUE) {
                Text(
                    text = stringResource(R.string.navigation_customization_max_visible, group.maxVisible),
                    modifier = Modifier.padding(bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            ordered.forEachIndexed { index, item ->
                // Opt-in entries absent from the saved order are not shown yet.
                val enabled = item.key in state.order && state.isEnabled(item.key)
                NavigationCustomizationRow(
                    item = item,
                    enabled = enabled,
                    canMoveUp = index > 0,
                    canMoveDown = index < ordered.lastIndex,
                    onToggle = { checked ->
                        val current = Preferences.navigationCustomization(group)
                        val currentVisible = available.count { it.key in current.order && current.isEnabled(it.key) }
                        val canChange =
                            if (checked) {
                                currentVisible < group.maxVisible
                            } else {
                                // "more" expands the second row, so the ribbon must always
                                // keep it reachable; it cannot be hidden here.
                                !(group == NavigationCustomizationGroup.AuroraRibbon && item.key == AURORA_RIBBON_MORE_KEY) &&
                                    currentVisible > group.minVisible
                            }
                        if (canChange) persist(group, current.withEnabled(item.key, checked))
                    },
                    onMoveUp = { persist(group, state.moved(item.key, -1)) },
                    onMoveDown = { persist(group, state.moved(item.key, 1)) },
                )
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
    val icon = navigationEditorIcon(item.iconRes)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = enabled,
                    role = Role.Checkbox,
                    onValueChange = onToggle,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = enabled, onCheckedChange = null)
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.padding(start = 4.dp).size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(item.titleRes),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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

/**
 * [painterResource] only supports vector and raster assets, but the category catalogs expose
 * StateListDrawable selectors such as `icon_home`. Rasterizing the resolved drawable keeps every
 * editor row renderable without changing the catalog keys, order or icon ids.
 */
@Composable
private fun navigationEditorIcon(
    @DrawableRes iconRes: Int,
): Painter {
    val context = LocalContext.current
    val iconSize = with(LocalDensity.current) { 20.dp.roundToPx() }
    return remember(iconRes, iconSize, context) {
        val bitmap = createBitmap(iconSize, iconSize)
        context.getDrawableCompat(iconRes)?.let { drawable ->
            // Force the selector to resolve its default (unchecked) item before drawing.
            drawable.setState(intArrayOf(android.R.attr.state_enabled))
            drawable.setBounds(0, 0, iconSize, iconSize)
            drawable.draw(Canvas(bitmap))
        }
        BitmapPainter(bitmap.asImageBitmap())
    }
}

private fun NavigationCustomizationState.orderedItems(
    available: List<NavigationCustomizationItem>,
): List<NavigationCustomizationItem> {
    val ordered = order.mapNotNull { key -> available.firstOrNull { it.key == key } }
    val missing = available.filterNot { item -> ordered.any { it.key == item.key } }
    return (ordered + missing).ifEmpty { available }
}
