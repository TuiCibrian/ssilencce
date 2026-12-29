package com.ssilencce.ui.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.ui.theme.AuroraDesign

/**
 * Profile header for the Aurora appearance: the same 56 dp glass circles as the floating Home
 * header actions (glass fill, hairline border, 2 dp elevation, 8 dp gap and the 4 dp side /
 * 1 dp vertical insets of the Home action slots). Back stays at the start, Edit and the existing
 * overflow menu at the end.
 */
@Composable
internal fun ProfileFloatingHeader(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCustomize: () -> Unit,
    onShareCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                // Match the Home action pills exactly: each action view is 64 x 56 dp, so the
                // painted 56 dp circle sits 4 dp from the side edges and 1 dp inside the 58 dp bar.
                .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ProfileFloatingCircle(
            iconRes = R.drawable.ic_back_24dp,
            contentDescription = stringResource(R.string.back_action),
            onClick = onBack,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileFloatingCircle(
                iconRes = R.drawable.ic_edit_24dp,
                contentDescription = stringResource(R.string.profile_edit),
                onClick = onEdit,
            )
            Box {
                ProfileFloatingCircle(
                    iconRes = R.drawable.ic_more_vert_24dp,
                    contentDescription = stringResource(R.string.action_more),
                    onClick = { menuExpanded = true },
                )
                ProfileOverflowMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    onShareCard = onShareCard,
                    onCustomize = onCustomize,
                )
            }
        }
    }
}

/** Shared profile overflow menu, used by the Aurora floating header and the regular app bar. */
@Composable
internal fun ProfileOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onShareCard: () -> Unit,
    onCustomize: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.profile_share_card_action)) },
            onClick = {
                onDismissRequest()
                onShareCard()
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_share_24dp),
                    contentDescription = null,
                )
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.profile_customize_title)) },
            onClick = {
                onDismissRequest()
                onCustomize()
            },
        )
    }
}

@Composable
private fun ProfileFloatingCircle(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(AuroraDesign.floatingCircleSize)
                .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(AuroraDesign.glass)
                .border(width = 1.dp, color = AuroraDesign.border, shape = CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = AuroraDesign.foreground,
            modifier = Modifier.size(24.dp),
        )
    }
}
