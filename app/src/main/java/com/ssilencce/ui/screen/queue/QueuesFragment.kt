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

package com.ssilencce.ui.screen.queue

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.ssilencce.R
import com.ssilencce.data.local.room.NamedQueueSummary
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.base.AbsMainActivityFragment
import com.ssilencce.ui.component.compose.AuroraEmptyState
import com.ssilencce.ui.component.compose.ObserveAsEvent
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.component.compose.container.InputModal
import com.ssilencce.ui.component.compose.floatingChromeBottomPadding
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.time.Duration.Companion.milliseconds

class QueuesFragment : AbsMainActivityFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    QueuesScreen(
                        playerViewModel = playerViewModel,
                        onOpenQueue = { queueId ->
                            if (isAdded) {
                                findNavController().navigate(
                                    R.id.nav_queue,
                                    Bundle().apply {
                                        putString(QueueFragment.ARG_QUEUE_ID, queueId)
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        applyWindowInsetsFromView(view)
        checkForMargins(view)
    }

    override fun onResume() {
        super.onResume()
        view?.let { checkForMargins(it) }
    }

    override fun onCreateMenu(
        menu: Menu,
        menuInflater: MenuInflater,
    ) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
}

@Composable
private fun QueuesScreen(
    playerViewModel: PlayerViewModel,
    onOpenQueue: (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val hapticFeedback = LocalHapticFeedback.current
    val playQueue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
    val queues by playerViewModel.namedQueuesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeQueueId by playerViewModel.activeNamedQueueIdFlow.collectAsStateWithLifecycle()
    val reorderLabel = stringResource(R.string.reorder_action)

    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var mergeSource by remember { mutableStateOf<NamedQueueSummary?>(null) }
    var reorderingQueues by remember { mutableStateOf<List<NamedQueueSummary>?>(null) }
    var draggedQueueId by remember { mutableStateOf<String?>(null) }

    val visibleQueues = reorderingQueues ?: queues
    val listState = rememberLazyListState()
    val reorderableListState =
        rememberReorderableLazyListState(listState) { from, to ->
            val current = reorderingQueues ?: queues
            val fromIndex = current.indexOfFirst { it.id == from.key }
            val toIndex = current.indexOfFirst { it.id == to.key }
            if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) {
                return@rememberReorderableLazyListState
            }
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            reorderingQueues =
                current.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
        }

    ObserveAsEvent(playerViewModel.namedQueueMessage) { message ->
        context.showToast(resources.getString(message.messageRes, *message.formatArgs.toTypedArray()))
    }

    // Release the local drag mirror once the persisted order is published. The bounded fallback
    // keeps the list usable if a commit is refused or the flow never changes.
    LaunchedEffect(queues) {
        val local = reorderingQueues ?: return@LaunchedEffect
        if (local.map { it.id } == queues.map { it.id }) {
            reorderingQueues = null
        }
    }
    LaunchedEffect(reorderingQueues, draggedQueueId) {
        if (reorderingQueues != null && draggedQueueId == null) {
            delay(1500.milliseconds)
            reorderingQueues = null
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = floatingChromeBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "queues_title") {
            Text(
                text = stringResource(R.string.queues_label),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        item(key = "queues_save") {
            Button(
                onClick = { showSaveDialog = true },
                enabled = playQueue.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.named_queue_save_current))
            }
        }

        item(key = "queues_saved_title") {
            Text(
                text = stringResource(R.string.queues_saved_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (visibleQueues.isEmpty()) {
            item(key = "queues_empty") {
                AuroraEmptyState(
                    title = stringResource(R.string.named_queue_none),
                    subtitle = stringResource(R.string.named_queue_none_summary),
                    iconRes = R.drawable.ic_queue_24dp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                )
            }
        } else {
            items(visibleQueues, key = { it.id }) { queue ->
                ReorderableItem(
                    state = reorderableListState,
                    key = queue.id,
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = null,
                            placementSpec = tween(220),
                            fadeOutSpec = tween(180),
                        ),
                ) { isDragging ->
                    SavedQueueRow(
                        queue = queue,
                        active = queue.id == activeQueueId,
                        dragging = isDragging,
                        dragHandleModifier =
                            Modifier.draggableHandle(
                                onDragStarted = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.GestureThresholdActivate,
                                    )
                                    draggedQueueId = queue.id
                                    reorderingQueues = queues
                                },
                                onDragStopped = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    playerViewModel.reorderNamedQueues(
                                        (reorderingQueues ?: queues).map { it.id },
                                    )
                                    draggedQueueId = null
                                },
                            ),
                        reorderLabel = reorderLabel,
                        onOpen = { onOpenQueue(queue.id) },
                        onRename = { renameTarget = queue },
                        onDelete = { deleteTarget = queue },
                        onMerge = { mergeSource = queue },
                        mergeEnabled = visibleQueues.size > 1,
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        QueueNameDialog(
            title = R.string.named_queue_save_title,
            initialName = "",
            onConfirm = { name ->
                playerViewModel.saveCurrentQueueAs(name)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
        )
    }

    renameTarget?.let { queue ->
        QueueNameDialog(
            title = R.string.named_queue_rename_title,
            initialName = queue.name,
            onConfirm = { name ->
                playerViewModel.renameNamedQueueStrict(queue.id, name)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { queue ->
        ConfirmModal(
            title = stringResource(R.string.named_queue_delete_title),
            message = stringResource(R.string.named_queue_delete_message, queue.name),
            confirmLabel = stringResource(R.string.delete_action),
            destructive = true,
            onConfirm = {
                playerViewModel.deleteNamedQueue(queue.id)
                deleteTarget = null
            },
            onDismissRequest = { deleteTarget = null },
        )
    }
    mergeSource?.let { source ->
        NamedQueueMergeDialog(
            source = source,
            targets = queues.filterNot { it.id == source.id },
            onDismiss = { mergeSource = null },
            onMerge = { targetQueueId, skipDuplicates ->
                mergeSource = null
                playerViewModel.mergeNamedQueues(source.id, targetQueueId, skipDuplicates)
            },
        )
    }
}

@Composable
private fun SavedQueueRow(
    queue: NamedQueueSummary,
    active: Boolean,
    dragging: Boolean,
    dragHandleModifier: Modifier,
    reorderLabel: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMerge: () -> Unit,
    mergeEnabled: Boolean,
) {
    ListItem(
        headlineContent = {
            Text(
                text = queue.name,
                color =
                    if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )
        },
        supportingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.named_queue_items, queue.itemCount))
                if (active) {
                    Text(
                        text = stringResource(R.string.named_queue_active),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        leadingContent = {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .then(dragHandleModifier)
                        .semantics { contentDescription = reorderLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMerge, enabled = !dragging && mergeEnabled) {
                    Icon(
                        painter = painterResource(R.drawable.ic_playlist_add_24dp),
                        contentDescription = stringResource(R.string.named_queue_merge),
                    )
                }
                IconButton(onClick = onRename, enabled = !dragging) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = stringResource(R.string.named_queue_rename),
                    )
                }
                IconButton(onClick = onDelete, enabled = !dragging) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_24dp),
                        contentDescription = stringResource(R.string.named_queue_remove),
                    )
                }
            }
        },
        colors =
            ListItemDefaults.colors(
                containerColor =
                    if (dragging) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        Color.Transparent
                    },
            ),
        modifier = Modifier.clickable(enabled = !dragging, onClick = onOpen),
    )
}

@Composable
private fun QueueNameDialog(
    @StringRes title: Int,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    InputModal(
        title = stringResource(title),
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
        initialValue = initialName,
        label = stringResource(R.string.named_queue_name_hint),
        confirmLabel = stringResource(R.string.action_save),
    )
}
