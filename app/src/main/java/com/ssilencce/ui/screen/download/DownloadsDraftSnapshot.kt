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

package com.ssilencce.ui.screen.download

import com.ssilencce.core.model.download.YtUrlResolution
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Process-recreation snapshot of the editable downloads state (run-12 fw2):
 * the Review & edit draft and the YouTube form fields. Written as JSON under
 * the app files directory (no Room change) so navigating to a library picker
 * — and even process death while it is open — loses nothing the user typed.
 */
@Serializable
internal data class DownloadsDraftSnapshot(
    val reviewDraft: DownloadsReviewDraft? = null,
    val youtubeResolution: YtUrlResolution? = null,
    val ytTitle: String = "",
    val ytArtists: String = "",
    val ytAlbum: String = "",
    val ytAlbumArtist: String = "",
    val ytComposer: String = "",
    val ytYear: String = "",
    val ytTrackNumber: String = "",
    val ytGenre: String = "",
    val ytCoverUrl: String = "",
    val ytCoverUri: String? = null,
    val ytLocalCoverPath: String? = null,
    val ytOutputRoot: String = "",
    val ytCreateArtistFolder: Boolean = true,
    val ytCreateAlbumFolder: Boolean = true,
) {
    val isEmpty: Boolean
        get() = reviewDraft == null && youtubeResolution == null
}

/** Current editable state as a snapshot, or null when nothing is being edited. */
internal fun DownloadsUiState.toDraftSnapshot(): DownloadsDraftSnapshot? {
    if (reviewDraft == null && youtubeResolution == null) return null
    return DownloadsDraftSnapshot(
        reviewDraft = reviewDraft,
        youtubeResolution = youtubeResolution,
        ytTitle = ytTitle,
        ytArtists = ytArtists,
        ytAlbum = ytAlbum,
        ytAlbumArtist = ytAlbumArtist,
        ytComposer = ytComposer,
        ytYear = ytYear,
        ytTrackNumber = ytTrackNumber,
        ytGenre = ytGenre,
        ytCoverUrl = ytCoverUrl,
        ytCoverUri = ytCoverUri,
        ytLocalCoverPath = ytLocalCoverPath,
        ytOutputRoot = ytOutputRoot,
        ytCreateArtistFolder = ytCreateArtistFolder,
        ytCreateAlbumFolder = ytCreateAlbumFolder,
    )
}

/**
 * File-backed snapshot store; callers never do IO themselves. Writes are
 * serialized through one ordered channel on an IO scope that outlives the
 * ViewModel, so clearing the draft (cancel/back/confirm) is persisted
 * immediately and can never be lost to a cancelled debounced collector or
 * overwritten by an older queued write. [writeNow] suspends until its write
 * lands (used before navigating to a library picker).
 */
internal object DownloadsDraftSnapshotStore {
    private val json = Json { ignoreUnknownKeys = true }

    private data class WriteRequest(
        val filesDir: File,
        val snapshot: DownloadsDraftSnapshot?,
        val done: CompletableDeferred<Unit>? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requests = Channel<WriteRequest>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (request in requests) {
                write(request.filesDir, request.snapshot)
                request.done?.complete(Unit)
            }
        }
    }

    private fun snapshotFile(filesDir: File): File = File(filesDir, "download_review_snapshot.json")

    fun read(filesDir: File): DownloadsDraftSnapshot? =
        runCatching {
            val file = snapshotFile(filesDir)
            if (!file.exists()) {
                null
            } else {
                json.decodeFromString<DownloadsDraftSnapshot>(file.readText()).takeUnless { it.isEmpty }
            }
        }.getOrNull()

    fun enqueueWrite(
        filesDir: File,
        snapshot: DownloadsDraftSnapshot?,
    ) {
        requests.trySend(WriteRequest(filesDir, snapshot))
    }

    suspend fun writeNow(
        filesDir: File,
        snapshot: DownloadsDraftSnapshot?,
    ) {
        val done = CompletableDeferred<Unit>()
        requests.trySend(WriteRequest(filesDir, snapshot, done))
        done.await()
    }

    private fun write(
        filesDir: File,
        snapshot: DownloadsDraftSnapshot?,
    ) {
        runCatching {
            val file = snapshotFile(filesDir)
            if (snapshot == null || snapshot.isEmpty) {
                file.delete()
            } else {
                file.writeText(json.encodeToString(snapshot))
            }
        }
    }
}
