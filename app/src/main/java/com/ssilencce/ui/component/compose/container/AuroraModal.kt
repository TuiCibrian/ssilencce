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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/** Shared dimensions of the modal/sheet pair used across the app. */
object AuroraContainerTokens {
    val modalCornerRadius = 18.dp
    val sheetCornerRadius = 24.dp
    val modalMaxWidth = 420.dp
    const val SCRIM_ALPHA = 0.32f
}

/**
 * Centred Aurora modal. Draws its own 0.32 scrim, so the platform window dim is removed; this is
 * the Compose entry point used by screens that do not need a DialogFragment host.
 */
@Composable
fun AuroraModal(
    title: String?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    dismissLabel: String? = null,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onDismiss: () -> Unit = onDismissRequest,
    onConfirm: (() -> Unit)? = null,
    destructive: Boolean = false,
    icon: Painter? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    AuroraDialogWindow(onDismissRequest = onDismissRequest) {
        AuroraModalContent(
            title = title,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            supportingText = supportingText,
            dismissLabel = dismissLabel,
            confirmLabel = confirmLabel,
            confirmEnabled = confirmEnabled,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
            destructive = destructive,
            icon = icon,
            content = content,
        )
    }
}

/**
 * Transparent full-window Dialog host. It removes the platform dim because the shared content
 * draws its own scrim; reused by every Compose entry point (modal, input, sheet host).
 */
@Composable
fun AuroraDialogWindow(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }
        content()
    }
}

/**
 * Content of a centred Aurora modal. Use it directly from a transparent DialogFragment host (see
 * [AuroraModalDialogFragment]) so View/XML screens share the exact same surface as Compose screens.
 */
@Composable
fun AuroraModalContent(
    title: String?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    dismissLabel: String? = null,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onDismiss: () -> Unit = onDismissRequest,
    onConfirm: (() -> Unit)? = null,
    destructive: Boolean = false,
    icon: Painter? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val aurora = Preferences.isAuroraAppearance
    val dismissInteraction = remember { MutableInteractionSource() }
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = AuroraContainerTokens.SCRIM_ALPHA))
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                    onClick = onDismissRequest,
                ).windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = AuroraContainerTokens.modalMaxWidth)
                    .heightIn(max = maxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            shape = RoundedCornerShape(AuroraContainerTokens.modalCornerRadius),
            color =
                if (aurora) {
                    AuroraDesign.glassStrong
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            border = if (aurora) BorderStroke(1.dp, AuroraDesign.border) else null,
            tonalElevation = if (aurora) 0.dp else 6.dp,
        ) {
            Box {
                Column(Modifier.padding(vertical = 12.dp)) {
                    if (title != null || icon != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (icon != null) {
                                Icon(
                                    painter = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = title.orEmpty(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).semantics { heading() },
                            )
                        }
                    }
                    if (!supportingText.isNullOrEmpty()) {
                        Text(
                            text = supportingText,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                        )
                    }
                    if (content != null) {
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f, fill = false)
                                    .padding(top = 4.dp),
                            content = content,
                        )
                    }
                    AuroraModalButtonRow(
                        dismissLabel = dismissLabel,
                        confirmLabel = confirmLabel,
                        confirmEnabled = confirmEnabled,
                        onDismiss = onDismiss,
                        onConfirm = onConfirm,
                        destructive = destructive,
                    )
                }
                AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize())
            }
        }
    }
}

/** Shared dismiss/primary button row of the modal and of custom modal content. */
@Composable
fun AuroraModalButtonRow(
    dismissLabel: String?,
    confirmLabel: String?,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)?,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
) {
    if (dismissLabel == null && (confirmLabel == null || onConfirm == null)) return
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .feedbackBottomChromeAnchor()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(1f))
        if (dismissLabel != null) {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        }
        if (confirmLabel != null && onConfirm != null) {
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors =
                    if (destructive) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
            ) {
                Text(confirmLabel)
            }
        }
    }
}
