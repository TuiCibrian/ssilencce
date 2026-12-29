/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.compose.container

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/**
 * Shared Aurora bottom sheet: 24 dp top corners, glass surface, drag handle and an optional title
 * row with a back arrow for a second step. Tall editors, scrolling lists and media pickers use
 * this container; short choice lists use [AuroraModal] instead.
 *
 * Dismissal gestures (drag down, scrim tap, Back) and nested scrolling (list first, then sheet) are
 * owned by the Material 3 [ModalBottomSheet] anchored state, so every caller gets them for free;
 * do not add a second drag handler on top of this container.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuroraSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val aurora = Preferences.isAuroraAppearance
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AuroraContainerTokens.sheetCornerRadius, topEnd = AuroraContainerTokens.sheetCornerRadius),
        containerColor =
            if (aurora) {
                AuroraDesign.glassStrong
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        contentColor =
            if (aurora) {
                AuroraDesign.foreground
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        tonalElevation = if (aurora) 0.dp else 1.dp,
        dragHandle =
            if (showDragHandle) {
                {
                    BottomSheetDefaults.DragHandle(
                        color =
                            if (aurora) {
                                AuroraDesign.foreground.copy(alpha = .24f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            } else {
                null
            },
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                if (title != null || onBack != null) {
                    AuroraSheetHeader(title = title, onBack = onBack)
                }
                // The sheet content shares the app-wide IME rule: when the window does not resize,
                // the keyboard inset shrinks the content so text fields stay above it. The shell
                // chrome sits behind the scrim, so no floating-chrome padding is added here.
                Column(modifier = Modifier.fillMaxWidth().imePadding()) {
                    content()
                }
            }
            // Draws inside the sheet window above its anchored bottom actions (or 8 dp above
            // the sheet bottom when the sheet has no action row).
            AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize())
        }
    }
}

/** Title row shared by the sheet and by custom sheet content (e.g. a two-step selection). */
@Composable
fun AuroraSheetHeader(
    title: String?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val aurora = Preferences.isAuroraAppearance
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_back_24dp),
                    contentDescription = stringResource(R.string.back_action),
                    tint =
                        if (aurora) {
                            AuroraDesign.foreground
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title.orEmpty(),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
    }
}

/**
 * Sheet surface for hosts that keep the platform [com.google.android.material.bottomsheet.BottomSheetDialogFragment]
 * (the View bridge), matching [AuroraSheet] colours, radius and border.
 */
@Composable
fun AuroraSheetSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val aurora = Preferences.isAuroraAppearance
    Surface(
        modifier = modifier,
        color =
            if (aurora) {
                AuroraDesign.glassStrong
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        border = if (aurora) BorderStroke(1.dp, AuroraDesign.border) else null,
        shape =
            RoundedCornerShape(
                topStart = AuroraContainerTokens.sheetCornerRadius,
                topEnd = AuroraContainerTokens.sheetCornerRadius,
            ),
        content = content,
    )
}
