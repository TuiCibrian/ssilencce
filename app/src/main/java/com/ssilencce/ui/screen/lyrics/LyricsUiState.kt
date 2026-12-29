package com.ssilencce.ui.screen.lyrics

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.ssilencce.data.model.lyrics.LyricsSource
import com.ssilencce.data.model.lyrics.SyncedLyrics
import kotlinx.coroutines.isActive

sealed class LyricsUiState(
    open val id: Long,
) {
    data class Loading(
        override val id: Long,
    ) : LyricsUiState(id)

    data class Empty(
        override val id: Long,
    ) : LyricsUiState(id)

    data class Instrumental(
        override val id: Long,
    ) : LyricsUiState(id)

    data class Plain(
        override val id: Long,
        val lyrics: String,
        /** Where the plain lyrics came from, for saving AI alignment results back to it. */
        val source: LyricsSource = LyricsSource.Downloaded,
    ) : LyricsUiState(id)

    data class Synced(
        override val id: Long,
        val syncedLyrics: SyncedLyrics,
    ) : LyricsUiState(id)
}

internal data class SelectableLyricLine(
    val id: Long,
    val text: String,
    /** Start of the synced line, or null for plain lyrics. */
    val startMs: Long? = null,
    /** End of the synced line, or null for plain lyrics. */
    val endMs: Long? = null,
)

internal fun plainLyricLines(lyrics: String): List<Pair<Long, String>> =
    lyrics.lines().mapIndexedNotNull { index, line ->
        if (line.isBlank()) null else index.toLong() to line.trim()
    }

internal fun LyricsUiState.selectableLines(): List<SelectableLyricLine> =
    when (this) {
        is LyricsUiState.Synced -> {
            syncedLyrics.lines.mapNotNull { line ->
                line.content.content.takeIf { it.isNotBlank() }?.let { text ->
                    SelectableLyricLine(line.id, text, line.start, line.end)
                }
            }
        }

        is LyricsUiState.Plain -> {
            plainLyricLines(lyrics).map { (id, text) -> SelectableLyricLine(id, text) }
        }

        else -> {
            emptyList()
        }
    }

/** Start times aligned with [selectableLines], or null when the lyrics are not synced. */
internal fun List<SelectableLyricLine>.lineStartsOrNull(): LongArray? {
    if (isEmpty() || any { it.startMs == null }) return null
    return LongArray(size) { index -> this[index].startMs ?: 0L }
}

/** Original line texts in display order, including blank lines used for alignment. */
internal fun LyricsUiState.originalLines(): List<String> =
    when (this) {
        is LyricsUiState.Synced -> syncedLyrics.lines.map { it.content.content }
        is LyricsUiState.Plain -> lyrics.lines()
        else -> emptyList()
    }

/**
 * Frame-driven playback position used to keep synced lyrics in step without polling the player.
 * When [isPlaying] is false the value snaps to [playerPosition] and no frames are requested.
 */
@Composable
fun rememberSmoothPlaybackPosition(
    playerPosition: Long,
    playbackSpeed: Float,
    isPlaying: Boolean,
): State<Long> {
    val position = remember { mutableLongStateOf(playerPosition) }
    LaunchedEffect(playerPosition, isPlaying) {
        val baseRealtime = SystemClock.elapsedRealtime()
        if (!isPlaying) {
            position.longValue = playerPosition
            return@LaunchedEffect
        }

        while (isActive) {
            withFrameNanos {
                val elapsed = SystemClock.elapsedRealtime() - baseRealtime
                position.longValue = playerPosition + (elapsed * playbackSpeed).toLong()
            }
        }
    }

    return position
}
