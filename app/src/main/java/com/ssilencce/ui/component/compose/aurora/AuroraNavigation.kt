package com.ssilencce.ui.component.compose.aurora

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import com.ssilencce.R
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.core.model.navigation.AURORA_RIBBON_MAX_VISIBLE_SLOTS
import com.ssilencce.core.model.navigation.NavigationCustomizationGroup
import com.ssilencce.core.model.navigation.NavigationCustomizationItem
import com.ssilencce.core.model.navigation.NavigationCustomizationState
import com.ssilencce.core.model.navigation.orderedItems
import com.ssilencce.ui.component.compose.container.AuroraActionRow
import com.ssilencce.ui.component.compose.container.AuroraModal
import com.ssilencce.ui.component.compose.container.AuroraSectionHeader
import com.ssilencce.ui.component.compose.profile.ProfileAvatar
import com.ssilencce.ui.screen.profile.ProfileHeaderSummary
import com.ssilencce.ui.theme.AURORA_NAVIGATION_ANIMATION_MS
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.ui.theme.auroraNavigationTween
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AuroraNavigation(
    destination: Int,
    playerExpanded: Boolean,
    playerAvailable: Boolean,
    onNavigate: (Int) -> Unit,
    onPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    moreExpanded: Boolean = false,
    onMore: () -> Unit = {},
    onSearchCategory: ((Int) -> Unit)? = null,
    ribbonState: NavigationCustomizationState = NavigationCustomizationState.default(NavigationCustomizationGroup.AuroraRibbon),
    moreState: NavigationCustomizationState = NavigationCustomizationState.default(NavigationCustomizationGroup.AuroraMore),
) {
    Column(modifier.background(AuroraDesign.glassStrong).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).navigationBarsPadding()) {
        val moreItems = NavigationCustomizationGroup.AuroraMore.orderedItems(moreState)
        if (moreItems.isNotEmpty()) {
            AnimatedVisibility(
                visible = moreExpanded,
                enter =
                    expandVertically(animationSpec = auroraNavigationTween(), expandFrom = Alignment.Bottom) +
                        fadeIn(animationSpec = auroraNavigationTween()),
                exit =
                    shrinkVertically(animationSpec = auroraNavigationTween(), shrinkTowards = Alignment.Bottom) +
                        fadeOut(animationSpec = auroraNavigationTween()),
            ) {
                Column {
                    HorizontalDivider(color = AuroraDesign.border)
                    NavigationRow(64.dp, moreItems.size) { item ->
                        moreItems.forEach { entry ->
                            when (entry.key) {
                                "search" -> NavigationItem(entry.iconRes, entry.titleRes, destination == R.id.nav_search && !playerExpanded, { onNavigate(R.id.nav_search) }, item)
                                "artists" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_artists, { onNavigate(R.id.nav_artists) }, item, onLongClick = onSearchCategory?.let { { it(R.id.nav_artists) } })
                                "playlists" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_playlists, { onNavigate(R.id.nav_playlists) }, item, onLongClick = onSearchCategory?.let { { it(R.id.nav_playlists) } })
                                "downloads" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_downloads, { onNavigate(R.id.nav_downloads) }, item)
                                "settings" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_settings, { onNavigate(R.id.nav_settings) }, item)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = AuroraDesign.border)
        val ribbonItems = NavigationCustomizationGroup.AuroraRibbon.orderedItems(ribbonState)
        if (ribbonItems.isNotEmpty()) {
            NavigationRow(71.dp, ribbonItems.size) { item ->
                ribbonItems.forEach { entry ->
                    when (entry.key) {
                        "home" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_home, { onNavigate(R.id.nav_home) }, item, onLongClick = onSearchCategory?.let { { it(R.id.nav_home) } })
                        "queue" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_queue, { onNavigate(R.id.nav_queue) }, item)
                        "player" -> NavigationItem(entry.iconRes, entry.titleRes, playerExpanded, onPlayer, item, playerAvailable)
                        "folders" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_folders, { onNavigate(R.id.nav_folders) }, item, onLongClick = onSearchCategory?.let { { it(R.id.nav_folders) } })
                        "albums" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_albums, { onNavigate(R.id.nav_albums) }, item, onLongClick = onSearchCategory?.let { { it(R.id.nav_albums) } })
                        "downloads" -> NavigationItem(entry.iconRes, entry.titleRes, !playerExpanded && destination == R.id.nav_downloads, { onNavigate(R.id.nav_downloads) }, item)
                        "more" -> NavigationItem(entry.iconRes, entry.titleRes, moreExpanded, onMore, item)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationRow(
    height: Dp,
    itemCount: Int = 5,
    content: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (itemCount <= 0) return@BoxWithConstraints
        // One to six entries share the full width equally; only a longer row scrolls,
        // keeping six slots visible.
        val slots = itemCount.coerceAtMost(MAX_FIXED_NAVIGATION_SLOTS)
        val available = (maxWidth - 4.dp).coerceAtLeast(0.dp)
        val scrollable = itemCount > MAX_FIXED_NAVIGATION_SLOTS
        val width = if (scrollable) (available / slots).coerceAtLeast(48.dp) else available / slots
        val scrollState = rememberScrollState()
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .then(if (scrollable) Modifier.horizontalScroll(scrollState) else Modifier)
                .padding(horizontal = 2.dp),
        ) {
            content(Modifier.width(width))
        }
    }
}

private const val MAX_FIXED_NAVIGATION_SLOTS = AURORA_RIBBON_MAX_VISIBLE_SLOTS

@Composable
private fun NavigationItem(
    icon: Int,
    label: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val description = stringResource(label)
    val background by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = .06f) else Color.Transparent,
        animationSpec = auroraNavigationTween(),
        label = "navigationItemBackground",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 42.dp else 0.dp,
        animationSpec = auroraNavigationTween(),
        label = "navigationIndicatorWidth",
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = auroraNavigationTween(),
        label = "navigationIndicatorAlpha",
    )
    val selectedColor = MaterialTheme.colorScheme.primary
    val iconTint by animateColorAsState(
        targetValue = if (selected) selectedColor else AuroraDesign.muted.copy(alpha = if (enabled) 1f else .38f),
        animationSpec = auroraNavigationTween(),
        label = "navigationIconTint",
    )
    Box(
        modifier
            .fillMaxHeight()
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(AuroraDesign.cornerRadius))
            .background(background)
            .combinedClickable(enabled = enabled, role = Role.Tab, onClick = onClick, onLongClick = onLongClick, onLongClickLabel = stringResource(R.string.search_label))
            .semantics {
                contentDescription = description
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .width(indicatorWidth)
                .height(3.dp)
                .alpha(indicatorAlpha)
                .background(selectedColor, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)),
        )
        Icon(painterResource(auroraNavigationIcon(icon, selected)), null, Modifier.size(26.dp), tint = iconTint)
    }
}

// Historical: foreground used by the retired category strip to keep selectable
// normal text at 4.5:1 or more over the moving ribbon. Kept intentionally with no
// current callers; AuroraDesign.muted stays unchanged for captions elsewhere.
private val AuroraInactiveTabColor = Color(0xFFDCDCDC)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AuroraLibraryDrawer(
    visible: Boolean,
    categories: List<CategoryInfo>,
    destination: Int,
    onNavigate: (Int) -> Unit,
    onDismiss: () -> Unit,
    onTopTracks: () -> Unit,
    onRecentlyAdded: () -> Unit,
    profileSummary: ProfileHeaderSummary = ProfileHeaderSummary(),
    onProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
    libraryState: NavigationCustomizationState = NavigationCustomizationState.default(NavigationCustomizationGroup.AuroraDrawerLibrary),
    discoverState: NavigationCustomizationState = NavigationCustomizationState.default(NavigationCustomizationGroup.AuroraDrawerDiscover),
    systemState: NavigationCustomizationState = NavigationCustomizationState.default(NavigationCustomizationGroup.AuroraDrawerSystem),
    onCustomizationChange: (NavigationCustomizationGroup, NavigationCustomizationState) -> Unit = { _, _ -> },
) {
    var mounted by remember { mutableStateOf(visible) }
    var shown by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var addSectionVisible by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            // Let the dialog window attach before starting the enter transition.
            withFrameNanos { }
            if (visible) shown = true
        } else {
            shown = false
            editing = false
            addSectionVisible = false
            dragging = false
            if (mounted) {
                delay(AURORA_NAVIGATION_ANIMATION_MS.toLong())
                if (!visible) mounted = false
            }
        }
    }
    if (!mounted) return

    val exitOrDismiss = {
        if (editing) {
            editing = false
            addSectionVisible = false
        } else {
            onDismiss()
        }
    }
    Dialog(onDismissRequest = exitOrDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // The drawer draws and fades its own scrim; remove the platform dialog dim so the whole
        // backdrop fades with the panel instead of appearing instantly.
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }
        val progress by animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = auroraNavigationTween(),
            label = "auroraDrawerProgress",
        )
        Box(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress }
                    .background(Color.Black.copy(alpha = .52f))
                    .clickable(
                        onClickLabel = stringResource(if (editing) R.string.action_done else R.string.close_action),
                        onClick = exitOrDismiss,
                    ),
            )
            Surface(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(.84f)
                    .graphicsLayer { translationX = -size.width * (1f - progress) }
                    .pointerInput(Unit) { detectTapGestures { } },
                color = AuroraDesign.glassStrong,
            ) {
                Column(
                    Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState(), enabled = !dragging)
                        .padding(vertical = 12.dp),
                ) {
                    AuroraDrawerHeader(
                        editing = editing,
                        profileSummary = profileSummary,
                        onProfile = onProfile,
                        onDone = {
                            editing = false
                            addSectionVisible = false
                        },
                        onLongPress = { editing = true },
                    )
                    val libraryEntries =
                        libraryDrawerEntries(
                            items = NavigationCustomizationGroup.AuroraDrawerLibrary.orderedItems(libraryState),
                            categories = categories,
                            destination = destination,
                            onNavigate = onNavigate,
                        )
                    val discoverEntries =
                        discoverDrawerEntries(
                            items = NavigationCustomizationGroup.AuroraDrawerDiscover.orderedItems(discoverState),
                            onNavigate = onNavigate,
                            onTopTracks = onTopTracks,
                            onRecentlyAdded = onRecentlyAdded,
                        )
                    val systemEntries =
                        systemDrawerEntries(
                            items = NavigationCustomizationGroup.AuroraDrawerSystem.orderedItems(systemState),
                            onNavigate = onNavigate,
                        )
                    if (libraryEntries.isNotEmpty()) {
                        AuroraDrawerGroup(
                            title = R.string.aurora_drawer_group_library,
                            group = NavigationCustomizationGroup.AuroraDrawerLibrary,
                            state = libraryState,
                            entries = libraryEntries,
                            editing = editing,
                            onRemove = { key ->
                                onCustomizationChange(
                                    NavigationCustomizationGroup.AuroraDrawerLibrary,
                                    libraryState.withEnabled(key, false),
                                )
                            },
                            onReorder = { next ->
                                onCustomizationChange(NavigationCustomizationGroup.AuroraDrawerLibrary, next)
                            },
                            onEnterEdit = { editing = true },
                            onDraggingChanged = { dragging = it },
                        )
                    }
                    if (discoverEntries.isNotEmpty()) {
                        AuroraDrawerGroup(
                            title = R.string.aurora_drawer_group_discover,
                            group = NavigationCustomizationGroup.AuroraDrawerDiscover,
                            state = discoverState,
                            entries = discoverEntries,
                            editing = editing,
                            onRemove = { key ->
                                onCustomizationChange(
                                    NavigationCustomizationGroup.AuroraDrawerDiscover,
                                    discoverState.withEnabled(key, false),
                                )
                            },
                            onReorder = { next ->
                                onCustomizationChange(NavigationCustomizationGroup.AuroraDrawerDiscover, next)
                            },
                            onEnterEdit = { editing = true },
                            onDraggingChanged = { dragging = it },
                        )
                    }
                    if (systemEntries.isNotEmpty()) {
                        AuroraDrawerGroup(
                            title = R.string.aurora_drawer_group_system,
                            group = NavigationCustomizationGroup.AuroraDrawerSystem,
                            state = systemState,
                            entries = systemEntries,
                            editing = editing,
                            onRemove = { key ->
                                onCustomizationChange(
                                    NavigationCustomizationGroup.AuroraDrawerSystem,
                                    systemState.withEnabled(key, false),
                                )
                            },
                            onReorder = { next ->
                                onCustomizationChange(NavigationCustomizationGroup.AuroraDrawerSystem, next)
                            },
                            onEnterEdit = { editing = true },
                            onDraggingChanged = { dragging = it },
                        )
                    }
                    if (editing) {
                        AuroraDrawerAddSectionRow(onClick = { addSectionVisible = true })
                    } else if (libraryEntries.isNotEmpty() || discoverEntries.isNotEmpty() || systemEntries.isNotEmpty()) {
                        AuroraUnavailableRow(R.string.aurora_custom_tags)
                    }
                }
            }
        }
    }
    if (addSectionVisible) {
        AuroraDrawerAddSectionDialog(
            libraryState = libraryState,
            discoverState = discoverState,
            systemState = systemState,
            onRestore = { group, key ->
                val state =
                    when (group) {
                        NavigationCustomizationGroup.AuroraDrawerLibrary -> libraryState
                        NavigationCustomizationGroup.AuroraDrawerDiscover -> discoverState
                        NavigationCustomizationGroup.AuroraDrawerSystem -> systemState
                        else -> null
                    }
                if (state != null) {
                    onCustomizationChange(group, state.withEnabled(key, true))
                    addSectionVisible = false
                }
            },
            onDismiss = { addSectionVisible = false },
        )
    }
}

private data class AuroraDrawerEntry(
    val key: String,
    val iconRes: Int,
    val titleRes: Int,
    val selected: Boolean = false,
    val role: Role = Role.Button,
    val onClick: () -> Unit,
)

private fun libraryDrawerEntries(
    items: List<NavigationCustomizationItem>,
    categories: List<CategoryInfo>,
    destination: Int,
    onNavigate: (Int) -> Unit,
): List<AuroraDrawerEntry> =
    items.mapNotNull { entry ->
        if (entry.key == "drawer_queue") {
            AuroraDrawerEntry(
                key = entry.key,
                iconRes = entry.iconRes,
                titleRes = entry.titleRes,
                selected = destination == R.id.nav_queue,
                role = Role.Tab,
                onClick = { onNavigate(R.id.nav_queue) },
            )
        } else {
            val category = entry.category ?: return@mapNotNull null
            val info = categories.firstOrNull { it.category == category } ?: return@mapNotNull null
            AuroraDrawerEntry(
                key = entry.key,
                iconRes = auroraNavigationIcon(info.category.iconRes, info.category.id == destination),
                titleRes = info.category.titleRes,
                selected = info.category.id == destination,
                role = Role.Tab,
                onClick = { onNavigate(info.category.id) },
            )
        }
    }

private fun discoverDrawerEntries(
    items: List<NavigationCustomizationItem>,
    onNavigate: (Int) -> Unit,
    onTopTracks: () -> Unit,
    onRecentlyAdded: () -> Unit,
): List<AuroraDrawerEntry> =
    items.mapNotNull { entry ->
        val onClick: () -> Unit =
            when (entry.key) {
                "most_played" -> onTopTracks
                "recently_added" -> onRecentlyAdded
                "search" -> drawerNavigationAction(R.id.nav_search, onNavigate)
                "tags" -> drawerNavigationAction(R.id.nav_tags, onNavigate)
                "drawer_downloads" -> drawerNavigationAction(R.id.nav_downloads, onNavigate)
                else -> return@mapNotNull null
            }
        AuroraDrawerEntry(
            key = entry.key,
            iconRes = entry.iconRes,
            titleRes = entry.titleRes,
            onClick = onClick,
        )
    }

private fun systemDrawerEntries(
    items: List<NavigationCustomizationItem>,
    onNavigate: (Int) -> Unit,
): List<AuroraDrawerEntry> =
    items.mapNotNull { entry ->
        val onClick: () -> Unit =
            when (entry.key) {
                "equalizer" -> drawerNavigationAction(R.id.nav_equalizer, onNavigate)
                "settings" -> drawerNavigationAction(R.id.nav_settings, onNavigate)
                else -> return@mapNotNull null
            }
        AuroraDrawerEntry(
            key = entry.key,
            iconRes = entry.iconRes,
            titleRes = entry.titleRes,
            onClick = onClick,
        )
    }

private fun drawerNavigationAction(
    id: Int,
    onNavigate: (Int) -> Unit,
): () -> Unit = { onNavigate(id) }

@Composable
private fun AuroraDrawerHeader(
    editing: Boolean,
    profileSummary: ProfileHeaderSummary,
    onProfile: () -> Unit,
    onDone: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    enabled = !editing,
                    role = Role.Button,
                    onClick = onProfile,
                    onLongClick = onLongPress,
                ).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProfileAvatar(
                profile = profileSummary.profile,
                size = 52.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = profileSummary.profile.username.ifBlank { stringResource(R.string.profile_default_name) },
                    modifier = Modifier.semantics { heading() },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = AuroraDesign.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.profile_card_view_profile),
                    fontSize = 12.sp,
                    color = AuroraDesign.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (editing) {
            TextButton(onClick = onDone) {
                Text(stringResource(R.string.action_done))
            }
        }
    }
}

@Composable
private fun AuroraDrawerGroup(
    title: Int,
    group: NavigationCustomizationGroup,
    state: NavigationCustomizationState,
    entries: List<AuroraDrawerEntry>,
    editing: Boolean,
    onRemove: (String) -> Unit,
    onReorder: (NavigationCustomizationState) -> Unit,
    onEnterEdit: () -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
) {
    Text(
        stringResource(title),
        Modifier.padding(start = 22.dp, top = 10.dp, bottom = 5.dp).semantics { heading() },
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = .08.em,
        color = AuroraDesign.muted,
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        val rowHeight = 56.dp
        val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }
        val keys = entries.map { it.key }
        // A pointer-input block keeps the closure it was created with until its keys change, so
        // values derived during composition (the dragged row index above all) must be read from
        // live state inside the gesture callbacks. Otherwise a drag that starts while
        // draggedKey is still null keeps seeing fromIndex == -1 and never moves or commits.
        val liveEntries by rememberUpdatedState(entries)
        val liveState by rememberUpdatedState(state)
        val liveOnReorder by rememberUpdatedState(onReorder)
        var draggedKey by remember(group) { mutableStateOf<String?>(null) }
        var dragOffset by remember(group) { mutableFloatStateOf(0f) }
        var dragTarget by remember(group) { mutableIntStateOf(-1) }
        var reorderGeneration by remember(group) { mutableIntStateOf(0) }
        val fromIndex = entries.indexOfFirst { it.key == draggedKey }
        LaunchedEffect(editing) {
            if (!editing && draggedKey != null) {
                draggedKey = null
                dragOffset = 0f
                dragTarget = -1
                onDraggingChanged(false)
            }
        }

        fun startDrag(key: String) {
            val index = liveEntries.indexOfFirst { it.key == key }
            if (index < 0) return
            draggedKey = key
            dragOffset = 0f
            dragTarget = index
            onDraggingChanged(true)
        }

        fun updateDrag(deltaY: Float) {
            val key = draggedKey ?: return
            val current = liveEntries
            val index = current.indexOfFirst { it.key == key }
            if (index < 0 || current.isEmpty()) return
            dragOffset += deltaY
            dragTarget = (index + (dragOffset / rowHeightPx).roundToInt()).coerceIn(0, current.lastIndex)
        }

        fun cancelDrag() {
            draggedKey = null
            dragOffset = 0f
            dragTarget = -1
            onDraggingChanged(false)
        }

        fun finishDrag() {
            val key = draggedKey
            val current = liveEntries
            if (key == null || current.isEmpty()) {
                cancelDrag()
                return
            }
            val from = current.indexOfFirst { it.key == key }
            val to = dragTarget.coerceIn(0, current.lastIndex)
            if (from >= 0 && to != from) {
                liveOnReorder(liveState.movedTo(key, current[to].key))
                // The row layout changes on drop; recreate the displacement animations at
                // zero so rows do not animate twice (layout move plus translation reset).
                reorderGeneration++
            }
            draggedKey = null
            dragOffset = 0f
            dragTarget = -1
            onDraggingChanged(false)
        }

        entries.forEachIndexed { index, entry ->
            key(entry.key, reorderGeneration, editing) {
                val isDragged = editing && entry.key == draggedKey
                val displacement =
                    if (!editing) {
                        0f
                    } else {
                        when {
                            fromIndex >= 0 && dragTarget > fromIndex && index in (fromIndex + 1)..dragTarget -> -rowHeightPx
                            fromIndex >= 0 && dragTarget < fromIndex && index in dragTarget until fromIndex -> rowHeightPx
                            else -> 0f
                        }
                    }
                val animatedDisplacement by animateFloatAsState(
                    targetValue = if (isDragged) 0f else displacement,
                    animationSpec = tween(160),
                    label = "drawerRowDisplacement",
                )
                val translationY =
                    if (isDragged && fromIndex >= 0) {
                        dragOffset.coerceIn(
                            -fromIndex * rowHeightPx,
                            (entries.lastIndex - fromIndex) * rowHeightPx,
                        )
                    } else {
                        animatedDisplacement
                    }
                AuroraDrawerRow(
                    entry = entry,
                    editing = editing,
                    rowModifier =
                        Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .zIndex(if (isDragged) 1f else 0f)
                            .graphicsLayer { this.translationY = translationY }
                            .then(
                                if (editing) {
                                    Modifier.pointerInput(entry.key, index, keys) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { startDrag(entry.key) },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                updateDrag(dragAmount.y)
                                            },
                                            onDragEnd = { finishDrag() },
                                            onDragCancel = { cancelDrag() },
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    dragHandleModifier =
                        Modifier.pointerInput(entry.key, index, keys) {
                            detectDragGestures(
                                onDragStart = { startDrag(entry.key) },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    updateDrag(dragAmount.y)
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = { cancelDrag() },
                            )
                        },
                    onLongPress = onEnterEdit,
                    onRemove = { onRemove(entry.key) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AuroraDrawerRow(
    entry: AuroraDrawerEntry,
    editing: Boolean,
    rowModifier: Modifier,
    dragHandleModifier: Modifier,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
) {
    val label = stringResource(entry.titleRes)
    if (editing) {
        val removeLabel = stringResource(R.string.aurora_drawer_remove_section)
        Row(
            rowModifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = removeLabel,
                        onClick = onRemove,
                    ).semantics { contentDescription = removeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .background(AuroraDesign.colors.error, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(11.dp)
                            .height(2.dp)
                            .background(Color.White, RoundedCornerShape(1.dp)),
                    )
                }
            }
            Icon(
                painterResource(entry.iconRes),
                contentDescription = null,
                modifier = Modifier.padding(start = 2.dp).size(22.dp),
                tint = if (entry.selected) MaterialTheme.colorScheme.primary else AuroraDesign.muted,
            )
            Text(
                label,
                Modifier.weight(1f).padding(horizontal = 14.dp),
                fontSize = 15.sp,
                color = AuroraDesign.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier.size(40.dp).then(dragHandleModifier),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_drawer_drag_handle_24dp),
                    contentDescription = stringResource(R.string.aurora_drawer_reorder_section),
                    modifier = Modifier.size(22.dp),
                    tint = AuroraDesign.muted,
                )
            }
        }
    } else {
        ListItem(
            content = { Text(label, fontSize = 15.sp) },
            leadingContent = { Icon(painterResource(entry.iconRes), null) },
            colors = ListItemDefaults.colors(containerColor = if (entry.selected) Color.White.copy(alpha = .06f) else Color.Transparent),
            modifier =
                rowModifier
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        role = entry.role,
                        onClick = entry.onClick,
                        onLongClick = onLongPress,
                        onLongClickLabel = stringResource(R.string.aurora_drawer_edit_mode),
                    ).semantics { if (entry.role == Role.Tab) selected = entry.selected },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AuroraDrawerAddSectionRow(onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        ListItem(
            content = { Text(stringResource(R.string.aurora_drawer_add_section), fontSize = 15.sp, color = AuroraDesign.foreground) },
            leadingContent = { Icon(painterResource(R.drawable.ic_add_24dp), null, tint = AuroraDesign.muted) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick),
        )
    }
}

@Composable
private fun AuroraDrawerAddSectionDialog(
    libraryState: NavigationCustomizationState,
    discoverState: NavigationCustomizationState,
    systemState: NavigationCustomizationState,
    onRestore: (NavigationCustomizationGroup, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sections =
        listOf(
            NavigationCustomizationGroup.AuroraDrawerLibrary to libraryState,
            NavigationCustomizationGroup.AuroraDrawerDiscover to discoverState,
            NavigationCustomizationGroup.AuroraDrawerSystem to systemState,
        ).mapNotNull { (group, state) ->
            val hidden =
                state.order
                    .mapNotNull { key -> group.itemByKey(key) }
                    .filter { it.isAvailable && !state.isEnabled(it.key) }
            if (hidden.isEmpty()) null else group to hidden
        }
    AuroraModal(
        title = stringResource(R.string.aurora_drawer_add_section_title),
        onDismissRequest = onDismiss,
        dismissLabel = stringResource(R.string.close_action),
        onDismiss = onDismiss,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 4.dp),
        ) {
            if (sections.isEmpty()) {
                Text(
                    stringResource(R.string.aurora_drawer_add_section_empty),
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    fontSize = 13.sp,
                    color = AuroraDesign.muted,
                )
            }
            sections.forEach { (group, hidden) ->
                AuroraSectionHeader(stringResource(group.titleRes))
                hidden.forEach { item ->
                    AuroraActionRow(
                        label = stringResource(item.titleRes),
                        iconRes = auroraNavigationIcon(item.iconRes, false),
                        onClick = { onRestore(group, item.key) },
                    )
                }
            }
        }
    }
}

private fun auroraNavigationIcon(
    icon: Int,
    selected: Boolean,
): Int =
    when (icon) {
        R.drawable.icon_home -> if (selected) R.drawable.ic_home_filled_24dp else R.drawable.ic_home_24dp
        R.drawable.icon_album -> if (selected) R.drawable.ic_album_filled_24dp else R.drawable.ic_album_24dp
        R.drawable.icon_artist -> if (selected) R.drawable.ic_artist_filled_24dp else R.drawable.ic_artist_24dp
        R.drawable.icon_album_artist -> R.drawable.ic_album_artist_24dp
        R.drawable.icon_folder -> if (selected) R.drawable.ic_folder_filled_24dp else R.drawable.ic_folder_24dp
        R.drawable.icon_genre -> if (selected) R.drawable.ic_radio_filled_24dp else R.drawable.ic_radio_24dp
        R.drawable.icon_year -> if (selected) R.drawable.ic_event_filled_24dp else R.drawable.ic_event_24dp
        R.drawable.icon_playlist -> R.drawable.ic_queue_music_24dp
        R.drawable.icon_music -> R.drawable.ic_music_note_24dp
        else -> icon
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AuroraUnavailableRow(
    title: Int,
    modifier: Modifier = Modifier,
) {
    ListItem(
        content = { Text(stringResource(title), color = AuroraDesign.muted) },
        supportingContent = { Text(stringResource(R.string.aurora_future_summary), fontSize = 12.sp, color = AuroraDesign.muted) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.semantics { disabled() },
    )
}

@Preview(widthDp = 392)
@Composable
private fun AuroraNavigationPreview() {
    SsilencceTheme(dynamicColor = false) {
        AuroraNavigation(R.id.nav_home, false, true, {}, {})
    }
}
