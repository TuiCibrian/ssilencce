/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.core.model.download

import kotlinx.serialization.Serializable

/** Pipeline stage of a [DownloadJob]; persisted after every step so work resumes. */
enum class DownloadStage {
    Queued,
    Matching,
    NeedsChoice,
    Downloading,
    Encoding,
    Tagging,
    Lyrics,
    Verifying,
    Done,
    Skipped,
    Failed,
    Cancelled,
}

/** Where a download job originated from. */
enum class DownloadSource {
    Spotify,
    YouTubeUrl,
}

/**
 * Live, non-persisted reason a job is waiting instead of actively progressing
 * (run-12 fw12c offline fix). Derived by the pipeline from the persisted
 * stage/error plus the active pause/network gate; never stored in Room.
 */
enum class DownloadWaitReason {
    Network,
    Wifi,
    Retry,
    Paused,
}

/**
 * One queued (or finished) song download.
 *
 * [progress] is in the 0..1 range for the current stage. [id] is the stable job id
 * used by `DownloadManager` actions; [collectionId] links album/playlist jobs to
 * their collection so a matching app playlist can be created or updated.
 */
@Serializable
data class DownloadJob(
    val id: String,
    val metadata: DownloadTrackMetadata,
    val source: DownloadSource,
    val ytUrl: String? = null,
    val stage: DownloadStage = DownloadStage.Queued,
    val progress: Float = 0f,
    val error: String? = null,
    val outputPath: String? = null,
    val lyricsStatus: LyricsStatus? = null,
    /** Match candidates persisted while the job waits in [DownloadStage.NeedsChoice] (run-12 wiring). */
    val candidates: List<YtCandidate> = emptyList(),
    val collectionId: String? = null,
    val createPlaylist: Boolean = false,
    val createdAt: Long,
    /** Derived live wait state (not persisted; see [DownloadWaitReason]). */
    val waitingReason: DownloadWaitReason? = null,
)

/** Whether a track is already in the library, still queued, or absent. */
enum class LibraryPresence {
    Missing,
    Present,
    Queued,
}
