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

package com.ssilencce.data.download

import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.core.model.download.YtCandidate
import kotlinx.coroutines.flow.Flow

/**
 * Owns the download queue and pipeline (github/fdroid only).
 *
 * [jobs] is the live queue; [recent] holds the last 10 finished downloads for
 * the Recent list. Work runs in the background with at most two songs at a
 * time, honouring the Wi-Fi-only option, and job state is persisted after every
 * step so an interrupted download resumes without losing progress.
 */
interface DownloadManager {
    val jobs: Flow<List<DownloadJob>>
    val recent: Flow<List<DownloadJob>>

    suspend fun enqueue(
        collection: DownloadCollection,
        createPlaylist: Boolean,
    )

    suspend fun enqueueTrack(metadata: DownloadTrackMetadata)

    suspend fun enqueueYouTube(
        url: String,
        metadata: DownloadTrackMetadata,
    )

    suspend fun choose(
        jobId: String,
        candidate: YtCandidate,
    )

    suspend fun chooseUrl(
        jobId: String,
        url: String,
    )

    suspend fun skip(jobId: String)

    suspend fun cancel(jobId: String)

    suspend fun retry(jobId: String)

    suspend fun retryFailed()

    suspend fun clearDone()

    suspend fun pauseAll()

    suspend fun resumeAll()

    /**
     * Reconciles persisted active stages that are not actually running (called
     * when the Downloads screen opens): resumes/re-hosts them when work can
     * run now, or normalizes orphaned active stages to queued so the UI never
     * shows a phantom active download.
     */
    suspend fun reconcileActiveStages()

    fun presence(metadata: DownloadTrackMetadata): Flow<LibraryPresence>

    /**
     * Shared presence map for every track registered via [trackPresenceQueries]
     * (and [presence]), keyed by `DownloadTrackMetadata.downloadsPresenceKey()`.
     * Recomputed only on coarse changes (job set/stage changes, library
     * invalidation, new registrations), never per progress tick (PERF-1).
     */
    val presenceByKey: Flow<Map<String, LibraryPresence>>

    /**
     * Replaces the tracked set with [metadatas] for inclusion in [presenceByKey],
     * so the shared computation stays bounded to the currently shown tracks.
     * ([presence] single-track queries register additively on top.)
     */
    fun trackPresenceQueries(metadatas: List<DownloadTrackMetadata>)
}
