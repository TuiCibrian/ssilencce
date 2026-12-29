package com.ssilencce.ui.screen.lyrics

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.lyrics.LyricsViewSettings
import com.ssilencce.core.model.lyrics.LyricsViewState
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.lyrics.SyncedLyrics
import com.ssilencce.ui.component.compose.AnimatedEqBars
import com.ssilencce.ui.component.compose.decoration.FadingEdges
import com.ssilencce.ui.component.compose.decoration.fadingEdges
import com.ssilencce.ui.component.compose.lyrics.LyricsView
import com.ssilencce.ui.component.compose.lyrics.lyricsSelectionHighlight
import com.ssilencce.ui.component.compose.lyrics.rememberLyricsSelectionColor
import com.ssilencce.ui.screen.lyrics.ai.AiLyricsEmptyContent
import com.ssilencce.ui.screen.player.PlayerViewModel

/**
 * Renders the lyrics states directly over whatever the caller draws behind them. The inline player
 * layer leaves the player's cover-tinted backdrop visible; the fullscreen layer paints its own
 * backdrop. Active synced lines are full-white and slightly larger/bolder, inactive lines muted.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun InlineLyricsContent(
    lyricsViewModel: LyricsViewModel,
    song: Song,
    playerViewModel: PlayerViewModel,
    uiState: LyricsUiState,
    settings: LyricsViewSettings,
    contentPadding: PaddingValues,
    fadingEdges: FadingEdges,
    contentColor: Color,
    textAlign: TextAlign?,
    isPlaying: Boolean,
    isPowerSaveMode: Boolean,
    animateDecorations: Boolean,
    inactiveTextAlpha: Float,
    showTranslation: Boolean = true,
    translations: List<String?> = emptyList(),
    selectionMode: Boolean = false,
    selectedLineIds: Set<Long> = emptySet(),
    onLineLongPress: (SyncedLyrics.Line) -> Unit = {},
    onLineSelectionToggle: (SyncedLyrics.Line) -> Unit = {},
    onPlainLineLongClick: (Long) -> Unit = {},
    onPlainLineSelectionToggle: (Long) -> Unit = {},
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        when (uiState) {
            is LyricsUiState.Empty -> {
                AiLyricsEmptyContent(
                    lyricsViewModel = lyricsViewModel,
                    song = song,
                    contentColor = contentColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            is LyricsUiState.Loading -> {
                if (animateDecorations) {
                    CircularWavyProgressIndicator(
                        color = contentColor,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.lyrics_loading),
                        color = contentColor,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            is LyricsUiState.Instrumental -> {
                AnimatedEqBars(
                    color = contentColor,
                    isPlaying = isPlaying,
                    barCount = 5,
                    animate = animateDecorations,
                    modifier =
                        Modifier
                            .size(56.dp)
                            .align(Alignment.Center),
                )
            }

            is LyricsUiState.Plain -> {
                val lines = remember(uiState.lyrics) { uiState.lyrics.lines() }
                val scrollState = rememberLazyListState()
                val selectionColor = rememberLyricsSelectionColor()

                val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                LaunchedEffect(song) {
                    scrollState.scrollToItem(0)
                }

                LazyColumn(
                    state = scrollState,
                    contentPadding = contentPadding,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .nestedScroll(rememberNestedScrollInteropConnection())
                            .fadingEdges(fadingEdges),
                ) {
                    itemsIndexed(lines) { index, line ->
                        val lineId = index.toLong()
                        val isSelected = selectionMode && lineId in selectedLineIds
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .lyricsSelectionHighlight(isSelected, selectionColor)
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode && line.isNotBlank()) {
                                                onPlainLineSelectionToggle(lineId)
                                            }
                                        },
                                        onLongClick = {
                                            if (line.isNotBlank()) {
                                                onPlainLineLongClick(lineId)
                                            }
                                        },
                                    ).then(
                                        if (selectionMode) {
                                            Modifier.semantics { selected = isSelected }
                                        } else {
                                            Modifier
                                        },
                                    ),
                        ) {
                            Text(
                                text = line.ifBlank { " " },
                                color = contentColor,
                                textAlign = textAlign,
                                style = settings.unsyncedStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val translation = translations.getOrNull(index)
                            if (showTranslation && !translation.isNullOrBlank()) {
                                Text(
                                    text = translation,
                                    color = contentColor.copy(alpha = .55f),
                                    textAlign = textAlign,
                                    style =
                                        settings.unsyncedStyle.copy(
                                            fontSize = settings.unsyncedStyle.fontSize * .84f,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            is LyricsUiState.Synced -> {
                val lyricsViewState = remember(uiState.syncedLyrics) { LyricsViewState(uiState.syncedLyrics) }

                val playerPosition by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()

                val smoothProgress by rememberSmoothPlaybackPosition(
                    playerPosition = playerPosition,
                    playbackSpeed = playbackSpeed,
                    isPlaying = isPlaying && animateDecorations,
                )

                LaunchedEffect(playerPosition, lyricsViewState) {
                    lyricsViewState.updatePosition(smoothProgress)
                }

                LyricsView(
                    state = lyricsViewState,
                    settings = settings,
                    contentPadding = contentPadding,
                    fadingEdges = fadingEdges,
                    contentColor = contentColor,
                    isPowerSaveMode = isPowerSaveMode,
                    inactiveTextAlpha = inactiveTextAlpha,
                    manualTranslations = if (showTranslation) translations else emptyList(),
                    selectionMode = selectionMode,
                    selectedLineIds = selectedLineIds,
                    onSeekTo = onSeekTo,
                    onLineLongPress = onLineLongPress,
                    onLineSelectionToggle = onLineSelectionToggle,
                )
            }
        }
    }
}
