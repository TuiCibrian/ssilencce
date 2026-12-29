package com.ssilencce.ui.component.compose.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraSheet
import com.ssilencce.ui.theme.AuroraDesign

private val ACTION_CIRCLE_SIZE = AuroraDesign.floatingCircleSize
private val ACTION_LABEL_SIZE = 11.sp

private data class SelectionActionSpec(
    val iconRes: Int,
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/**
 * Aurora bottom sheet shown while lyric lines are selected. The first page groups the line
 * actions in a round-button grid; the second page holds the A-B repeat options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSelectionSheet(
    selectedCount: Int,
    showRepeatPage: Boolean,
    plainLyrics: Boolean,
    canRepeatSelection: Boolean,
    canSetRepeatStart: Boolean,
    canSetRepeatEnd: Boolean,
    abRepeatActive: Boolean,
    hasSong: Boolean,
    canTranslate: Boolean,
    onDismissRequest: () -> Unit,
    onCloseSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onShowRepeatPage: (Boolean) -> Unit,
    onSetFavoriteLine: () -> Unit,
    onShareAsCard: () -> Unit,
    onCreateEdit: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onTranslate: () -> Unit,
    onEditLyrics: () -> Unit,
    onSync: () -> Unit,
    onRepeatSelectedLines: () -> Unit,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAbRepeat: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    AuroraSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp),
        ) {
            if (showRepeatPage) {
                RepeatPage(
                    plainLyrics = plainLyrics,
                    canRepeatSelection = canRepeatSelection,
                    canSetRepeatStart = canSetRepeatStart,
                    canSetRepeatEnd = canSetRepeatEnd,
                    abRepeatActive = abRepeatActive,
                    onBack = { onShowRepeatPage(false) },
                    onRepeatSelectedLines = onRepeatSelectedLines,
                    onSetA = onSetA,
                    onSetB = onSetB,
                    onClearAbRepeat = onClearAbRepeat,
                )
            } else {
                ActionsPage(
                    selectedCount = selectedCount,
                    hasSong = hasSong,
                    canTranslate = canTranslate,
                    onCloseSelection = onCloseSelection,
                    onSelectAll = onSelectAll,
                    onSetFavoriteLine = onSetFavoriteLine,
                    onShareAsCard = onShareAsCard,
                    onCreateEdit = onCreateEdit,
                    onCopy = onCopy,
                    onShare = onShare,
                    onTranslate = onTranslate,
                    onEditLyrics = onEditLyrics,
                    onSync = onSync,
                    onShowRepeatPage = { onShowRepeatPage(true) },
                )
            }
        }
    }
}

@Composable
private fun ActionsPage(
    selectedCount: Int,
    hasSong: Boolean,
    canTranslate: Boolean,
    onCloseSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onSetFavoriteLine: () -> Unit,
    onShareAsCard: () -> Unit,
    onCreateEdit: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onTranslate: () -> Unit,
    onEditLyrics: () -> Unit,
    onSync: () -> Unit,
    onShowRepeatPage: () -> Unit,
) {
    val hasSelection = selectedCount > 0
    val actions =
        listOf(
            SelectionActionSpec(
                iconRes = R.drawable.ic_push_pin_24dp,
                label = stringResource(R.string.lyrics_action_favorite_line),
                enabled = hasSelection && hasSong,
                onClick = onSetFavoriteLine,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_image_24dp,
                label = stringResource(R.string.lyrics_share_as_card),
                enabled = hasSelection,
                onClick = onShareAsCard,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_edit_24dp,
                label = stringResource(R.string.lyrics_create_edit),
                enabled = hasSelection,
                onClick = onCreateEdit,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_content_copy_24dp,
                label = stringResource(android.R.string.copy),
                enabled = hasSelection,
                onClick = onCopy,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_share_24dp,
                label = stringResource(R.string.action_share),
                enabled = hasSelection,
                onClick = onShare,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_translate_24dp,
                label = stringResource(R.string.lyrics_action_translate),
                enabled = hasSong && canTranslate,
                onClick = onTranslate,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_edit_note_24dp,
                label = stringResource(R.string.lyrics_action_edit_lyrics),
                enabled = hasSong,
                onClick = onEditLyrics,
            ),
            SelectionActionSpec(
                iconRes = R.drawable.ic_sync_24dp,
                label = stringResource(R.string.lyrics_sync_mode),
                enabled = hasSong,
                onClick = onSync,
            ),
        )

    SheetHeader(
        title = stringResource(R.string.lyrics_lines_selected, selectedCount),
        onClose = onCloseSelection,
        action = {
            TextButton(
                onClick = onSelectAll,
                colors = ButtonDefaults.textButtonColors(contentColor = AuroraDesign.foreground),
            ) {
                Text(stringResource(R.string.select_all_title))
            }
        },
    )

    actions.chunked(4).forEach { rowActions ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            rowActions.forEach { action ->
                SelectionAction(
                    action = action,
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(4 - rowActions.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }

    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        color = AuroraDesign.border,
    )
    RepeatRow(onClick = onShowRepeatPage)
}

@Composable
private fun SelectionAction(
    action: SelectionActionSpec,
    modifier: Modifier = Modifier,
) {
    val color = if (action.enabled) AuroraDesign.foreground else AuroraDesign.foreground.copy(alpha = .32f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
                .padding(vertical = 6.dp)
                .fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(ACTION_CIRCLE_SIZE)
                    .background(AuroraDesign.foreground.copy(alpha = .06f), CircleShape)
                    .border(1.dp, AuroraDesign.foreground.copy(alpha = .12f), CircleShape),
        ) {
            Icon(
                painter = painterResource(action.iconRes),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = action.label,
            color = color,
            fontSize = ACTION_LABEL_SIZE,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun RepeatRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_repeat_24dp),
            contentDescription = null,
            tint = AuroraDesign.foreground,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(R.string.lyrics_repeat_actions),
            color = AuroraDesign.foreground,
            style = MaterialTheme.typography.bodyLarge,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right_24dp),
            contentDescription = null,
            tint = AuroraDesign.secondary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun RepeatPage(
    plainLyrics: Boolean,
    canRepeatSelection: Boolean,
    canSetRepeatStart: Boolean,
    canSetRepeatEnd: Boolean,
    abRepeatActive: Boolean,
    onBack: () -> Unit,
    onRepeatSelectedLines: () -> Unit,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAbRepeat: () -> Unit,
) {
    SheetHeader(
        title = stringResource(R.string.repeat_options_title),
        onClose = onBack,
        back = true,
    )
    if (plainLyrics) {
        Text(
            text = stringResource(R.string.lyrics_repeat_needs_sync),
            color = AuroraDesign.secondary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
    SheetTextRow(
        text = stringResource(R.string.lyrics_repeat_selected_lines),
        enabled = canRepeatSelection,
        onClick = onRepeatSelectedLines,
    )
    SheetTextRow(
        text = stringResource(R.string.ab_repeat_set_a_here),
        enabled = canSetRepeatStart,
        onClick = onSetA,
    )
    SheetTextRow(
        text = stringResource(R.string.ab_repeat_set_b_here),
        enabled = canSetRepeatEnd,
        onClick = onSetB,
    )
    if (abRepeatActive) {
        SheetTextRow(
            text = stringResource(R.string.ab_repeat_clear),
            enabled = true,
            onClick = onClearAbRepeat,
        )
    }
}

@Composable
private fun SheetHeader(
    title: String,
    onClose: () -> Unit,
    back: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp),
    ) {
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(if (back) R.drawable.ic_back_24dp else R.drawable.ic_close_24dp),
                contentDescription = stringResource(if (back) R.string.back_action else R.string.close_action),
                tint = AuroraDesign.foreground,
            )
        }
        Text(
            text = title,
            color = AuroraDesign.foreground,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
        )
        action?.invoke()
    }
}

@Composable
private fun SheetTextRow(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val color = if (enabled) AuroraDesign.foreground else AuroraDesign.foreground.copy(alpha = .32f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
