/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.download

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.R
import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadCollectionKind
import com.ssilencce.core.model.download.DownloadEditedField
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadOutputPaths
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.core.model.download.SpotifyAlbumSummary
import com.ssilencce.core.model.download.SpotifyPlaylistSummary
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.core.model.download.YtMatch
import com.ssilencce.core.model.download.YtUrlResolution
import com.ssilencce.core.model.download.downloadsPresenceKey
import com.ssilencce.data.download.DownloadManager
import com.ssilencce.data.download.DownloadsFeature
import com.ssilencce.data.download.MusicCatalog
import com.ssilencce.data.download.YouTubeMusicMatcher
import com.ssilencce.data.local.repository.SongRepository
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.core.context.GlobalContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/** Pages of the single-destination Downloads flow (screens 1–6 of the canvas are pages, not destinations). */
enum class DownloadsPage {
    Home,
    Search,
    Detail,
    Queue,
    YouTubeForm,
}

/** Search tabs of the catalog search page. */
enum class DownloadsSearchTab {
    Songs,
    Albums,
    Playlists,
}

/** Whether the review draft edits a single track or a whole collection. */
enum class DownloadsReviewKind {
    Track,
    Collection,
}

/** Per-track editable fields of the review draft; [source] stays for diffing and preserved identity fields. */
@Serializable
data class DownloadsTrackDraft(
    val source: DownloadTrackMetadata,
    val title: String,
    val artists: String,
    val trackNumber: String,
)

/**
 * Review & edit draft (run-12 fw): shared fields shown once and applied to
 * every track (blank shared album/artist/year/genre keeps each track's own
 * value in a collection), destination root + album-folder layout, and a
 * picked shared cover (bounded internal JPEG path once copied).
 */
@Serializable
data class DownloadsReviewDraft(
    val kind: DownloadsReviewKind,
    val collection: DownloadCollection? = null,
    val tracks: List<DownloadsTrackDraft>,
    val album: String,
    val albumArtist: String,
    val composer: String = "",
    val year: String,
    val genre: String,
    val coverUri: String? = null,
    val coverLocalPath: String? = null,
    val destinationRoot: String,
    val createArtistFolder: Boolean,
    val createAlbumFolder: Boolean,
    val createPlaylist: Boolean = true,
    /** Track indices already in the library (run-12 fw2, 4A); shown badged and skipped by default. */
    val ownedIndices: Set<Int> = emptySet(),
    /** Owned track indices the user chose to download anyway (5A checkbox). */
    val downloadAnywayIndices: Set<Int> = emptySet(),
    /** Internal JPEG copy of the owned song's embedded cover when it differs from catalog (6A). */
    val ownedCoverPath: String? = null,
    /** Whether new downloads use [ownedCoverPath] instead of the catalog cover (6A). */
    val useOwnedCover: Boolean = false,
)

/** One transient feedback message shown through the app-wide Aurora snackbar host. */
data class DownloadsUiMessage(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
)

/**
 * Immutable UI state of the Downloads flow. [presence] is keyed by
 * [downloadsPresenceKey] so rows can render their download/queued/in-library
 * action without collecting one flow per row.
 */
data class DownloadsUiState(
    val page: DownloadsPage = DownloadsPage.Home,
    val showNotice: Boolean = false,
    val linkText: String = "",
    val linkBusy: Boolean = false,
    val searchQuery: String = "",
    val searchTab: DownloadsSearchTab = DownloadsSearchTab.Songs,
    val trackResults: List<DownloadTrackMetadata> = emptyList(),
    val albumResults: List<SpotifyAlbumSummary> = emptyList(),
    val playlistResults: List<SpotifyPlaylistSummary> = emptyList(),
    val searchTotal: Int = 0,
    val searchLoading: Boolean = false,
    val searchLoadingMore: Boolean = false,
    val searchFailed: Boolean = false,
    val detail: DownloadCollection? = null,
    val detailLoading: Boolean = false,
    val detailFailed: Boolean = false,
    val presence: Map<String, LibraryPresence> = emptyMap(),
    /** Owned-library matches (4A) keyed like [presence]; computed off-main from a cached index. */
    val ownedByKey: Map<String, OwnedSongRef> = emptyMap(),
    val jobs: List<DownloadJob> = emptyList(),
    val recent: List<DownloadJob> = emptyList(),
    val choiceJobId: String? = null,
    val choiceLoading: Boolean = false,
    val choiceMatch: YtMatch? = null,
    val choiceSelectedVideoId: String? = null,
    val choicePasteUrl: String = "",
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
    /** Bounded internal JPEG copied from [ytCoverUri] at pick time (run-12 wiring). */
    val ytLocalCoverPath: String? = null,
    /** Absolute destination root shown in the form (last chosen folder, else the library root). */
    val ytOutputRoot: String = "",
    val ytCreateArtistFolder: Boolean = true,
    val ytCreateAlbumFolder: Boolean = true,
    /** Active review & edit draft, null while no review is open (run-12 fw). */
    val reviewDraft: DownloadsReviewDraft? = null,
) {
    val searchHasMore: Boolean
        get() {
            val loaded =
                when (searchTab) {
                    DownloadsSearchTab.Songs -> trackResults.size
                    DownloadsSearchTab.Albums -> albumResults.size
                    DownloadsSearchTab.Playlists -> playlistResults.size
                }
            return loaded < searchTotal
        }

    val detailNewCount: Int
        get() {
            val collection = detail ?: return 0
            return collection.tracks.count {
                presence[downloadsPresenceKey(it)] != LibraryPresence.Present &&
                    downloadsPresenceKey(it) !in ownedByKey
            }
        }

    val detailPresentCount: Int
        get() {
            val collection = detail ?: return 0
            return collection.tracks.count {
                presence[downloadsPresenceKey(it)] == LibraryPresence.Present ||
                    downloadsPresenceKey(it) in ownedByKey
            }
        }
}

/**
 * State holder of the Downloads flow. Codes only against the revision-2 shared
 * contract: [MusicCatalog] (Deezer + song.link, resolved lazily so the flow
 * still opens before the catalog binding lands), [DownloadManager] and
 * [YouTubeMusicMatcher]. No credential is ever touched.
 */
class DownloadsViewModel(
    context: Context,
    private val downloadManager: DownloadManager,
    private val youTubeMatcher: YouTubeMusicMatcher,
    private val songRepository: SongRepository,
) : ViewModel() {
    private val appContext: Context = context.applicationContext
    private val _state = MutableStateFlow(DownloadsUiState(showNotice = isAvailable && !Preferences.downloadsNoticeShown))
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<DownloadsUiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<DownloadsUiMessage> = _messages.asSharedFlow()

    private var searchJob: Job? = null
    private var presenceJob: Job? = null
    private var ownedJob: Job? = null
    private var ownedTrackJob: Job? = null

    // TTL-cached owned-library index (4A): one library snapshot serves every
    // screen until it ages out; recomputation only narrows it per track set.
    private var ownedIndexCache: Map<String, List<OwnedIndexEntry>>? = null
    private var ownedIndexAtMs: Long = 0L
    private val ownedIndexMutex = kotlinx.coroutines.sync.Mutex()

    /** Owned-library index TTL: one snapshot serves every screen in quick succession. */
    private val ownedIndexTtlMs = 60_000L

    /** Whether this build carries the downloads feature (false on playstore). */
    val isAvailable: Boolean
        get() = downloadsFeature()?.isAvailable == true

    private val catalog: MusicCatalog?
        get() = runCatching { GlobalContext.getOrNull()?.get<MusicCatalog>() }.getOrNull()

    init {
        viewModelScope.launch {
            downloadManager.jobs.collect { jobs -> _state.update { it.copy(jobs = jobs) } }
        }
        viewModelScope.launch {
            downloadManager.recent.collect { recent -> _state.update { it.copy(recent = recent) } }
        }
        // Restore the editable snapshot first (process recreation), then keep
        // it persisted (debounced) while the user edits (run-12 fw2).
        viewModelScope.launch {
            val restored =
                withContext(Dispatchers.IO) {
                    runCatching { DownloadsDraftSnapshotStore.read(appContext.filesDir) }.getOrNull()
                }
            if (restored != null) restoreDraftSnapshot(restored)
            _state
                .map { it.toDraftSnapshot() }
                .distinctUntilChanged()
                .debounce(SNAPSHOT_DEBOUNCE_MS)
                .collect { snapshot ->
                    DownloadsDraftSnapshotStore.enqueueWrite(appContext.filesDir, snapshot)
                }
        }
    }

    private fun restoreDraftSnapshot(snapshot: DownloadsDraftSnapshot) {
        _state.update { current ->
            current.copy(
                reviewDraft = snapshot.reviewDraft ?: current.reviewDraft,
                page = if (snapshot.youtubeResolution != null) DownloadsPage.YouTubeForm else current.page,
                youtubeResolution = snapshot.youtubeResolution ?: current.youtubeResolution,
                ytTitle = snapshot.ytTitle,
                ytArtists = snapshot.ytArtists,
                ytAlbum = snapshot.ytAlbum,
                ytAlbumArtist = snapshot.ytAlbumArtist,
                ytComposer = snapshot.ytComposer,
                ytYear = snapshot.ytYear,
                ytTrackNumber = snapshot.ytTrackNumber,
                ytGenre = snapshot.ytGenre,
                ytCoverUrl = snapshot.ytCoverUrl,
                ytCoverUri = snapshot.ytCoverUri,
                ytLocalCoverPath = snapshot.ytLocalCoverPath,
                ytOutputRoot = snapshot.ytOutputRoot.ifBlank { current.ytOutputRoot },
                ytCreateArtistFolder = snapshot.ytCreateArtistFolder,
                ytCreateAlbumFolder = snapshot.ytCreateAlbumFolder,
            )
        }
    }

    /**
     * Queues the current editable state to the snapshot store immediately
     * (ordered with the debounced writes) so a cancel/back/confirm survives
     * process death without waiting for the debounce window.
     */
    private fun persistSnapshotAsync() {
        DownloadsDraftSnapshotStore.enqueueWrite(appContext.filesDir, _state.value.toDraftSnapshot())
    }

    /**
     * Persists the current editable snapshot before navigating to a library
     * picker, then runs [onDone] on the main thread (run-12 fw2).
     */
    fun persistDraftSnapshotNow(onDone: () -> Unit) {
        val snapshot = _state.value.toDraftSnapshot()
        viewModelScope.launch {
            DownloadsDraftSnapshotStore.writeNow(appContext.filesDir, snapshot)
            onDone()
        }
    }

    /** Reconciles orphaned active stages when the Downloads screen opens (run-12 fw3). */
    fun onScreenShown() {
        if (!isAvailable) return
        viewModelScope.launch {
            runCatching { downloadManager.reconcileActiveStages() }
                .onFailure { error -> android.util.Log.w("DownloadsViewModel", "Stage reconcile failed", error) }
        }
    }

    // region Notice

    /** Enqueue stashed until the one-time notice is accepted (run-12 wiring). */
    private var pendingAfterNotice: (() -> Unit)? = null

    /**
     * Gates every NEW enqueue behind the one-time responsibility notice:
     * without acceptance the action is stashed (nothing is enqueued) and the
     * notice is shown; accepting runs it, "Not now" drops it silently.
     */
    private fun withNoticeGate(action: () -> Unit) {
        if (Preferences.downloadsNoticeShown) {
            action()
        } else {
            pendingAfterNotice = action
            _state.update { it.copy(showNotice = true) }
        }
    }

    fun dismissNotice(accepted: Boolean) {
        val pending = pendingAfterNotice
        pendingAfterNotice = null
        if (accepted) {
            Preferences.downloadsNoticeShown = true
            _state.update { it.copy(showNotice = false) }
            pending?.invoke()
        } else {
            _state.update { it.copy(showNotice = false) }
        }
    }

    // endregion

    // region Navigation between pages

    fun goHome() {
        if (_state.value.page == DownloadsPage.YouTubeForm) {
            clearYouTubeForm(openQueue = false)
        } else {
            _state.update { it.copy(page = DownloadsPage.Home) }
        }
    }

    fun goBack(): Boolean {
        val current = _state.value
        if (current.page == DownloadsPage.Home) return false
        if (current.page == DownloadsPage.YouTubeForm) {
            clearYouTubeForm(openQueue = false)
        } else {
            _state.update { it.copy(page = DownloadsPage.Home) }
        }
        return true
    }

    /**
     * Drops the pending YouTube link/form so cancel/back lands on the
     * Downloads home and never restores the abandoned form after process
     * recreation; [openQueue] routes to the queue after a successful enqueue.
     */
    private fun clearYouTubeForm(openQueue: Boolean) {
        _state.update { current ->
            current.copy(
                page = if (openQueue) DownloadsPage.Queue else DownloadsPage.Home,
                linkBusy = false,
                youtubeResolution = null,
                ytTitle = "",
                ytArtists = "",
                ytAlbum = "",
                ytAlbumArtist = "",
                ytComposer = "",
                ytYear = "",
                ytTrackNumber = "",
                ytGenre = "",
                ytCoverUrl = "",
                ytCoverUri = null,
                ytLocalCoverPath = null,
                ytOutputRoot = "",
                ytCreateArtistFolder = true,
                ytCreateAlbumFolder = true,
            )
        }
        persistSnapshotAsync()
    }

    fun openSearch() = _state.update { it.copy(page = DownloadsPage.Search) }

    fun openQueue() = _state.update { it.copy(page = DownloadsPage.Queue) }

    // endregion

    // region Link card / share intent

    fun onLinkTextChange(value: String) = _state.update { it.copy(linkText = value) }

    /** Resolves a pasted or shared link: YouTube links open the form, catalog links resolve to a detail or a queued track. */
    fun submitLink(raw: String = _state.value.linkText) {
        val link = extractDownloadUrl(raw)
        if (link == null) {
            message(R.string.downloads_link_invalid)
            return
        }
        when {
            isYouTubeLink(link) -> resolveYouTubeLink(link)
            isCatalogLink(link) -> resolveCatalogLink(link)
            else -> message(R.string.downloads_link_invalid)
        }
    }

    private fun resolveYouTubeLink(link: String) {
        _state.update { it.copy(linkBusy = true) }
        viewModelScope.launch {
            val resolution =
                try {
                    youTubeMatcher.resolveUrl(link)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            _state.update { it.copy(linkBusy = false) }
            if (resolution == null) {
                message(R.string.downloads_youtube_failed)
            } else {
                val meta = resolution.suggestedMetadata
                _state.update { current ->
                    current.copy(
                        page = DownloadsPage.YouTubeForm,
                        youtubeResolution = resolution,
                        ytTitle = meta.title,
                        ytArtists = meta.artists.joinToString(", "),
                        ytAlbum = meta.album.orEmpty(),
                        ytAlbumArtist = meta.albumArtist.orEmpty(),
                        ytComposer = meta.composer.orEmpty(),
                        ytYear = meta.year?.toString().orEmpty(),
                        ytTrackNumber = meta.trackNumber?.toString().orEmpty(),
                        ytGenre = meta.genre.orEmpty(),
                        ytCoverUrl = meta.coverUrl.orEmpty(),
                        ytCoverUri = null,
                        ytLocalCoverPath = null,
                        ytOutputRoot = downloadsEffectiveRootPath(),
                        ytCreateArtistFolder = Preferences.downloadsCreateArtistFolder,
                        ytCreateAlbumFolder = Preferences.downloadsCreateAlbumFolder,
                    )
                }
            }
        }
    }

    private fun resolveCatalogLink(link: String) {
        val catalog = catalog
        if (catalog == null) {
            message(R.string.downloads_catalog_unavailable)
            return
        }
        _state.update { it.copy(linkBusy = true) }
        viewModelScope.launch {
            val collection =
                try {
                    catalog.resolve(link)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            _state.update { it.copy(linkBusy = false) }
            if (collection == null) {
                message(R.string.downloads_link_failed)
                return@launch
            }
            when (collection.kind) {
                DownloadCollectionKind.Track -> {
                    val track = collection.tracks.firstOrNull()
                    if (track != null) {
                        // Review & edit before enqueue (notice gate runs on confirm).
                        openTrackReview(track)
                    } else {
                        message(R.string.downloads_link_failed)
                    }
                }

                DownloadCollectionKind.Album,
                DownloadCollectionKind.Playlist,
                -> {
                    openCollection(collection)
                }
            }
        }
    }

    // endregion

    // region Catalog search

    fun onSearchQueryChange(query: String) {
        _state.update { it.copy(searchQuery = query) }
        scheduleSearch()
    }

    fun onSearchTabChange(tab: DownloadsSearchTab) {
        if (_state.value.searchTab == tab) return
        _state.update { it.copy(searchTab = tab) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(reset = true) }
    }

    fun loadMoreResults() {
        val current = _state.value
        if (current.searchLoading || current.searchLoadingMore || !current.searchHasMore) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(reset = false) }
    }

    private fun scheduleSearch() {
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                delay(SEARCH_DEBOUNCE_MS)
                runSearch(reset = true)
            }
    }

    private suspend fun runSearch(reset: Boolean) {
        val current = _state.value
        val query = current.searchQuery.trim()
        if (query.isEmpty()) {
            _state.update {
                it.copy(
                    trackResults = emptyList(),
                    albumResults = emptyList(),
                    playlistResults = emptyList(),
                    searchTotal = 0,
                    searchLoading = false,
                    searchLoadingMore = false,
                    searchFailed = false,
                )
            }
            trackPresence(emptyList())
            return
        }
        val catalog = catalog
        if (catalog == null) {
            _state.update { it.copy(searchLoading = false, searchLoadingMore = false, searchFailed = true) }
            message(R.string.downloads_catalog_unavailable)
            return
        }
        val offset =
            if (reset) {
                0
            } else {
                when (current.searchTab) {
                    DownloadsSearchTab.Songs -> current.trackResults.size
                    DownloadsSearchTab.Albums -> current.albumResults.size
                    DownloadsSearchTab.Playlists -> current.playlistResults.size
                }
            }
        _state.update {
            if (reset) it.copy(searchLoading = true, searchFailed = false) else it.copy(searchLoadingMore = true)
        }
        try {
            when (current.searchTab) {
                DownloadsSearchTab.Songs -> {
                    val page = catalog.searchTracks(query, offset)
                    _state.update {
                        val merged = if (reset) page.items else it.trackResults + page.items
                        it.copy(
                            trackResults = merged,
                            searchTotal = page.total,
                            searchLoading = false,
                            searchLoadingMore = false,
                        )
                    }
                    trackPresence(_state.value.trackResults)
                }

                DownloadsSearchTab.Albums -> {
                    val page = catalog.searchAlbums(query, offset)
                    _state.update {
                        val merged = if (reset) page.items else it.albumResults + page.items
                        it.copy(
                            albumResults = merged,
                            searchTotal = page.total,
                            searchLoading = false,
                            searchLoadingMore = false,
                        )
                    }
                }

                DownloadsSearchTab.Playlists -> {
                    val page = catalog.searchPlaylists(query, offset)
                    _state.update {
                        val merged = if (reset) page.items else it.playlistResults + page.items
                        it.copy(
                            playlistResults = merged,
                            searchTotal = page.total,
                            searchLoading = false,
                            searchLoadingMore = false,
                        )
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            _state.update { it.copy(searchLoading = false, searchLoadingMore = false, searchFailed = true) }
            message(R.string.downloads_search_failed)
        }
    }

    // endregion

    // region Collection detail

    fun openAlbum(id: String) = loadDetail { catalog -> catalog.album(id) }

    fun openPlaylist(id: String) = loadDetail { catalog -> catalog.playlist(id) }

    fun openCollection(collection: DownloadCollection) {
        _state.update { it.copy(page = DownloadsPage.Detail, detail = collection, detailLoading = false, detailFailed = false) }
        trackPresence(collection.tracks)
    }

    private fun loadDetail(load: suspend (MusicCatalog) -> DownloadCollection) {
        val catalog = catalog
        if (catalog == null) {
            _state.update { it.copy(page = DownloadsPage.Detail, detailLoading = false, detailFailed = true) }
            message(R.string.downloads_catalog_unavailable)
            return
        }
        _state.update { it.copy(page = DownloadsPage.Detail, detailLoading = true, detailFailed = false) }
        viewModelScope.launch {
            val collection =
                try {
                    load(catalog)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            if (collection == null) {
                _state.update { it.copy(detailLoading = false, detailFailed = true) }
                message(R.string.downloads_link_failed)
            } else {
                openCollection(collection)
            }
        }
    }

    // endregion

    // region Review & edit (run-12 fw)

    /** Absolute path of the configured library root (the destination default). */
    fun downloadsLibraryRootPath(): String = Preferences.startDirectory.path

    /** Effective default destination: the last chosen downloads folder, else the library root. */
    fun downloadsEffectiveRootPath(): String = Preferences.downloadsOutputRoot?.takeIf { it.isNotBlank() } ?: Preferences.startDirectory.path

    /** Already-granted SAF volume to seed the destination tree picker, if any. */
    fun downloadsSafTreeInitialUri(): Uri? = Preferences.safVolumeUris.firstOrNull()?.let { runCatching { Uri.parse(it) }.getOrNull() }

    private fun persistDownloadsDefaults(
        root: String,
        createArtistFolder: Boolean,
        createAlbumFolder: Boolean,
    ) {
        Preferences.downloadsOutputRoot = root.takeIf { it.isNotBlank() && it != Preferences.startDirectory.path }
        Preferences.downloadsCreateArtistFolder = createArtistFolder
        Preferences.downloadsCreateAlbumFolder = createAlbumFolder
    }

    private fun trackDraftOf(metadata: DownloadTrackMetadata): DownloadsTrackDraft =
        DownloadsTrackDraft(
            source = metadata,
            title = metadata.title,
            artists = metadata.artists.joinToString(", "),
            trackNumber = metadata.trackNumber?.toString().orEmpty(),
        )

    /** Opens the review step for one catalog track (search row, detail row, share link). */
    fun openTrackReview(metadata: DownloadTrackMetadata) {
        val hasChosenRoot = !metadata.outputRootPath.isNullOrBlank()
        _state.update { current ->
            current.copy(
                reviewDraft =
                    DownloadsReviewDraft(
                        kind = DownloadsReviewKind.Track,
                        tracks = listOf(trackDraftOf(metadata)),
                        album = metadata.album.orEmpty(),
                        albumArtist = metadata.albumArtist.orEmpty(),
                        composer = metadata.composer.orEmpty(),
                        year = metadata.year?.toString().orEmpty(),
                        genre = metadata.genre.orEmpty(),
                        coverLocalPath = metadata.localCoverPath,
                        destinationRoot = metadata.outputRootPath?.takeIf { it.isNotBlank() } ?: downloadsEffectiveRootPath(),
                        createArtistFolder =
                            if (hasChosenRoot) {
                                metadata.effectiveCreateArtistFolder
                            } else {
                                Preferences.downloadsCreateArtistFolder
                            },
                        createAlbumFolder = if (hasChosenRoot) metadata.createAlbumFolder else Preferences.downloadsCreateAlbumFolder,
                    ),
            )
        }
        refreshDraftOwned()
    }

    /** Opens the review step for the open album/playlist detail collection. */
    fun openCollectionReview() {
        val collection = _state.value.detail ?: return

        fun <T> commonValue(values: List<T?>): T? {
            val first = values.firstOrNull() ?: return null
            return if (values.all { it == first }) first else null
        }

        val tracks = collection.tracks
        _state.update { current ->
            current.copy(
                reviewDraft =
                    DownloadsReviewDraft(
                        kind = DownloadsReviewKind.Collection,
                        collection = collection,
                        tracks = tracks.map { trackDraftOf(it) },
                        album = commonValue(tracks.map { it.album }).orEmpty(),
                        albumArtist = commonValue(tracks.map { it.albumArtist }).orEmpty(),
                        composer = commonValue(tracks.map { it.composer }).orEmpty(),
                        year = commonValue(tracks.map { it.year })?.toString().orEmpty(),
                        genre = commonValue(tracks.map { it.genre }).orEmpty(),
                        destinationRoot = downloadsEffectiveRootPath(),
                        createArtistFolder = Preferences.downloadsCreateArtistFolder,
                        createAlbumFolder = Preferences.downloadsCreateAlbumFolder,
                    ),
            )
        }
        refreshDraftOwned()
    }

    fun dismissReview() {
        _state.update { it.copy(reviewDraft = null) }
        persistSnapshotAsync()
    }

    fun onReviewSharedChange(
        album: String? = null,
        albumArtist: String? = null,
        composer: String? = null,
        year: String? = null,
        genre: String? = null,
    ) {
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(
                reviewDraft =
                    draft.copy(
                        album = album ?: draft.album,
                        albumArtist = albumArtist ?: draft.albumArtist,
                        composer = composer ?: draft.composer,
                        year = year ?: draft.year,
                        genre = genre ?: draft.genre,
                    ),
            )
        }
    }

    fun onReviewTrackChange(
        index: Int,
        title: String? = null,
        artists: String? = null,
        trackNumber: String? = null,
    ) {
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            val track = draft.tracks.getOrNull(index) ?: return@update current
            val updated =
                track.copy(
                    title = title ?: track.title,
                    artists = artists ?: track.artists,
                    trackNumber = trackNumber ?: track.trackNumber,
                )
            current.copy(reviewDraft = draft.copy(tracks = draft.tracks.toMutableList().apply { set(index, updated) }))
        }
    }

    fun onReviewCreateAlbumFolderChange(value: Boolean) =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(createAlbumFolder = value))
        }

    fun onReviewCreateArtistFolderChange(value: Boolean) =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(createArtistFolder = value))
        }

    /** 5A: per-row opt-in to download an owned song anyway (default: skip). */
    fun onReviewDownloadAnywayChange(
        index: Int,
        checked: Boolean,
    ) = _state.update { current ->
        val draft = current.reviewDraft ?: return@update current
        val next =
            if (checked) {
                draft.downloadAnywayIndices + index
            } else {
                draft.downloadAnywayIndices - index
            }
        current.copy(reviewDraft = draft.copy(downloadAnywayIndices = next))
    }

    /** 6A: choose the library cover or the catalog cover for the new downloads. */
    fun onReviewUseOwnedCoverChange(useLibraryCover: Boolean) =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            // Choosing either side supersedes a gallery pick so the preview,
            // the built tracks and the tagger all agree on one cover.
            current.copy(
                reviewDraft =
                    draft.copy(
                        useOwnedCover = useLibraryCover && draft.ownedCoverPath != null,
                        coverUri = null,
                        coverLocalPath = null,
                    ),
            )
        }

    /**
     * Computes owned matches (4A) for the open draft off the main thread and
     * stamps the owned indices; a cover comparison (6A) follows for the first
     * owned track. Safe to call when the index is already warm: the cached
     * snapshot is reused and no library query repeats per row.
     */
    private fun refreshDraftOwned() {
        val draft = _state.value.reviewDraft ?: return
        ownedJob?.cancel()
        ownedJob =
            viewModelScope.launch {
                val owned = computeOwned(draft.tracks.map { it.source })
                if (_state.value.reviewDraft
                        ?.tracks
                        ?.map { it.source } != draft.tracks.map { it.source }
                ) {
                    return@launch
                }
                val indices =
                    draft.tracks.indices
                        .filter { index ->
                            downloadsPresenceKey(draft.tracks[index].source) in owned
                        }.toSet()
                _state.update { current ->
                    val currentDraft = current.reviewDraft ?: return@update current
                    current.copy(
                        ownedByKey = current.ownedByKey + owned,
                        reviewDraft = currentDraft.copy(ownedIndices = currentDraft.ownedIndices + indices),
                    )
                }
                if (indices.isEmpty()) return@launch
                val firstOwned = draft.tracks[indices.min()].source
                val ref = owned[downloadsPresenceKey(firstOwned)] ?: return@launch
                val catalogCover = firstOwned.coverUrl ?: draft.collection?.coverUrl
                val compared = compareOwnedCover(appContext, ref.song, catalogCover)
                if (compared == null) return@launch
                _state.update { current ->
                    val currentDraft = current.reviewDraft ?: return@update current
                    if (currentDraft.tracks.map { it.source } == draft.tracks.map { it.source }) {
                        current.copy(reviewDraft = currentDraft.copy(ownedCoverPath = compared))
                    } else {
                        current
                    }
                }
            }
    }

    /** Owned matches for [metas] from the TTL-cached index, keyed by presence key. IO only. */
    private suspend fun computeOwned(metas: List<DownloadTrackMetadata>): Map<String, OwnedSongRef> {
        if (metas.isEmpty()) return emptyMap()
        val index = ownedLibraryIndex()
        return metas
            .mapNotNull { metadata ->
                findOwnedSong(metadata, index)?.let { downloadsPresenceKey(metadata) to it }
            }.toMap()
    }

    /** One library snapshot (MediaStore + extra-format via `songs()`) per TTL window. */
    private suspend fun ownedLibraryIndex(): Map<String, List<OwnedIndexEntry>> =
        ownedIndexMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = ownedIndexCache
            if (cached != null && now - ownedIndexAtMs < ownedIndexTtlMs) {
                cached
            } else {
                val built =
                    withContext(Dispatchers.IO) {
                        runCatching { buildOwnedIndex(songRepository.songs()) }
                            .getOrDefault(emptyMap())
                    }
                ownedIndexCache = built
                ownedIndexAtMs = System.currentTimeMillis()
                built
            }
        }

    /** Recomputes owned matches for [metas] and merges them into state (bounded per screen). */
    private fun trackOwned(metas: List<DownloadTrackMetadata>) {
        if (metas.isEmpty()) return
        ownedTrackJob?.cancel()
        ownedTrackJob =
            viewModelScope.launch {
                val owned = computeOwned(metas)
                if (owned.isNotEmpty()) {
                    _state.update { it.copy(ownedByKey = it.ownedByKey + owned) }
                }
            }
    }

    fun onReviewCreatePlaylistChange(value: Boolean) =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(createPlaylist = value))
        }

    fun onReviewDestinationPicked(path: String) =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(destinationRoot = path))
        }

    fun resetReviewDestination() = onReviewDestinationPicked(downloadsLibraryRootPath())

    /** Back to the catalog cover (drops a gallery pick and the owned-cover choice). */
    fun clearReviewCover() =
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(coverUri = null, coverLocalPath = null, useOwnedCover = false))
        }

    /**
     * Stores the picked shared cover immediately (preview) and copies it to a
     * bounded internal JPEG like the YouTube form does; a cancelled pick
     * (null) leaves the current cover untouched.
     */
    fun onReviewCoverPicked(uri: String?) {
        if (uri.isNullOrBlank()) return
        _state.update { current ->
            val draft = current.reviewDraft ?: return@update current
            current.copy(reviewDraft = draft.copy(coverUri = uri, coverLocalPath = null, useOwnedCover = false))
        }
        viewModelScope.launch {
            val copied =
                withContext(Dispatchers.IO) {
                    runCatching { copyPickedCover(Uri.parse(uri)) }.getOrNull()
                }
            if (copied == null) {
                if (_state.value.reviewDraft?.coverUri == uri) {
                    message(R.string.downloads_cover_pick_failed)
                }
            } else {
                _state.update { current ->
                    val draft = current.reviewDraft
                    if (draft?.coverUri == uri) current.copy(reviewDraft = draft.copy(coverLocalPath = copied)) else current
                }
            }
        }
    }

    /** Absolute path the first reviewed track would save to (live preview via the shared rule). */
    fun reviewPathPreview(): String {
        val draft = _state.value.reviewDraft ?: return ""
        val first = draft.tracks.firstOrNull() ?: return ""
        return DownloadOutputPaths.absolutePath(draft.destinationRoot, buildReviewedTrack(draft, first, 0))
    }

    /**
     * Builds the edited track: shared fields override every track (in a
     * collection a blank shared field keeps the track's own value; for a
     * single track blank clears), per-track fields come from its draft row,
     * and the destination/layout are frozen onto the metadata. Changed
     * editable fields are recorded so catalog enrichment never overwrites
     * them (including cleared ones).
     */
    private fun buildReviewedTrack(
        draft: DownloadsReviewDraft,
        track: DownloadsTrackDraft,
        index: Int,
    ): DownloadTrackMetadata {
        val source = track.source
        val parsedArtists =
            track.artists
                .split(',', '/')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        val sharedAlbum = draft.album.trim()
        val sharedAlbumArtist = draft.albumArtist.trim()
        val sharedComposer = draft.composer.trim()
        val sharedGenre = draft.genre.trim()
        val sharedYear =
            draft.year
                .trim()
                .toIntOrNull()
                ?.takeIf { it > 0 }
        val isSingle = draft.kind == DownloadsReviewKind.Track
        val pickedCover =
            if (draft.useOwnedCover && draft.ownedCoverPath != null) {
                draft.ownedCoverPath
            } else {
                draft.coverLocalPath
            }
        // 5A: an owned track the user did not opt to re-download carries the
        // existing library path so the pipeline skips it against that file
        // (created playlists keep the library song, in order).
        val ownedSkipPath =
            if (index in draft.ownedIndices && index !in draft.downloadAnywayIndices) {
                _state.value.ownedByKey[downloadsPresenceKey(source)]?.path
            } else {
                null
            }
        val built =
            source.copy(
                title = track.title.trim().ifBlank { source.title },
                artists = if (track.artists.isBlank()) emptyList() else parsedArtists.ifEmpty { source.artists },
                albumArtist = sharedAlbumArtist.ifBlank { if (isSingle) null else source.albumArtist },
                composer = sharedComposer.ifBlank { if (isSingle) null else source.composer },
                album = sharedAlbum.ifBlank { if (isSingle) null else source.album },
                year = sharedYear ?: if (isSingle) null else source.year,
                trackNumber =
                    track.trackNumber
                        .trim()
                        .toIntOrNull()
                        ?.takeIf { it > 0 },
                genre = sharedGenre.ifBlank { if (isSingle) null else source.genre },
                // A picked cover travels as its internal copy; clearing the
                // pick returns to the catalog cover (single drafts start with
                // the source local cover, so untouched drafts keep it via
                // pickedCover). Collections without a pick keep per-track covers.
                coverUrl = if (pickedCover != null) null else source.coverUrl,
                localCoverPath =
                    when {
                        pickedCover != null -> pickedCover
                        isSingle -> null
                        else -> source.localCoverPath
                    },
                outputRootPath = draft.destinationRoot.takeIf { it.isNotBlank() },
                createArtistFolder = draft.createArtistFolder,
                createAlbumFolder = draft.createAlbumFolder,
                ownedLibraryPath = ownedSkipPath,
            )
        return built.copy(editedFields = editedFieldsVs(source, built))
    }

    private fun editedFieldsVs(
        source: DownloadTrackMetadata,
        built: DownloadTrackMetadata,
    ): List<String> =
        buildList {
            if (built.title != source.title) add(DownloadEditedField.TITLE)
            if (built.artists != source.artists) add(DownloadEditedField.ARTISTS)
            if (built.albumArtist != source.albumArtist) add(DownloadEditedField.ALBUM_ARTIST)
            if (built.composer != source.composer) add(DownloadEditedField.COMPOSER)
            if (built.album != source.album) add(DownloadEditedField.ALBUM)
            if (built.year != source.year) add(DownloadEditedField.YEAR)
            if (built.trackNumber != source.trackNumber) add(DownloadEditedField.TRACK_NUMBER)
            if (built.genre != source.genre) add(DownloadEditedField.GENRE)
            if (built.coverUrl != source.coverUrl || built.localCoverPath != source.localCoverPath) add(DownloadEditedField.COVER)
        }

    /**
     * Confirms the review: freezes the destination defaults, builds the edited
     * tracks and enqueues behind the one-time notice gate (the draft stays
     * open behind the notice so "Not now" loses nothing).
     */
    fun confirmReview() {
        val draft = _state.value.reviewDraft ?: return
        if (draft.tracks.isEmpty() || draft.tracks.any { it.title.isBlank() }) return
        // 5A single track: an owned song kept at the default (skip) enqueues
        // nothing; the user already has the song.
        if (
            draft.kind == DownloadsReviewKind.Track &&
            0 in draft.ownedIndices &&
            0 !in draft.downloadAnywayIndices
        ) {
            message(R.string.downloads_owned_badge)
            dismissReview()
            return
        }
        persistDownloadsDefaults(draft.destinationRoot, draft.createArtistFolder, draft.createAlbumFolder)
        val editedTracks = draft.tracks.mapIndexed { index, track -> buildReviewedTrack(draft, track, index) }
        when (draft.kind) {
            DownloadsReviewKind.Track -> {
                val track = editedTracks.first()
                withNoticeGate {
                    viewModelScope.launch {
                        downloadManager.enqueueTrack(track)
                        message(R.string.downloads_queued_track)
                        dismissReview()
                    }
                }
            }

            DownloadsReviewKind.Collection -> {
                val collection = draft.collection ?: return
                withNoticeGate {
                    viewModelScope.launch {
                        downloadManager.enqueue(collection.copy(tracks = editedTracks), draft.createPlaylist)
                        message(R.string.downloads_queued_track)
                        dismissReview()
                        openQueue()
                    }
                }
            }
        }
    }

    // endregion

    // region Library pick (run-12 fw2)

    /**
     * Applies a library-picker result to the field that opened it ([context]
     * is the opaque key passed when navigating). Multi values join with the
     * configured tag separator; an album pick also fills album artist, year
     * and genre and routes its cover through the bounded-JPEG cover path.
     */
    fun applyLibraryPick(
        context: String,
        values: List<String>,
        albumArtist: String? = null,
        albumYear: Int = 0,
        albumGenre: String? = null,
        albumCoverUri: String? = null,
    ) {
        val cleaned =
            values
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        if (cleaned.isEmpty()) return
        val joined = downloadsJoinedPickValues(cleaned)
        when {
            context.startsWith(CONTEXT_REVIEW_ARTISTS) -> {
                val index = context.removePrefix(CONTEXT_REVIEW_ARTISTS).toIntOrNull() ?: return
                onReviewTrackChange(index, artists = joined)
            }

            context == CONTEXT_REVIEW_ALBUM -> {
                _state.update { current ->
                    val draft = current.reviewDraft ?: return@update current
                    current.copy(
                        reviewDraft =
                            draft.copy(
                                album = cleaned.first(),
                                albumArtist = albumArtist?.takeIf { it.isNotBlank() } ?: draft.albumArtist,
                                year = if (albumYear > 0) albumYear.toString() else draft.year,
                                genre = albumGenre?.takeIf { it.isNotBlank() } ?: draft.genre,
                            ),
                    )
                }
                if (!albumCoverUri.isNullOrBlank()) onReviewCoverPicked(albumCoverUri)
            }

            context == CONTEXT_REVIEW_ALBUM_ARTIST -> {
                onReviewSharedChange(albumArtist = joined)
            }

            context == CONTEXT_REVIEW_GENRE -> {
                onReviewSharedChange(genre = joined)
            }

            context == CONTEXT_YT_ARTISTS -> {
                onYtFieldChange(artists = joined)
            }

            context == CONTEXT_YT_ALBUM -> {
                onYtFieldChange(
                    album = cleaned.first(),
                    albumArtist = albumArtist?.takeIf { it.isNotBlank() },
                    year = if (albumYear > 0) albumYear.toString() else null,
                    genre = albumGenre?.takeIf { it.isNotBlank() },
                )
                if (!albumCoverUri.isNullOrBlank()) onYtCoverPicked(albumCoverUri)
            }

            context == CONTEXT_YT_ALBUM_ARTIST -> {
                onYtFieldChange(albumArtist = joined)
            }

            context == CONTEXT_YT_GENRE -> {
                onYtFieldChange(genre = joined)
            }
        }
    }

    // endregion

    // region Queue actions

    fun cancelJob(jobId: String) = viewModelScope.launch { downloadManager.cancel(jobId) }

    fun skipJob(jobId: String) = viewModelScope.launch { downloadManager.skip(jobId) }

    fun retryJob(jobId: String) = viewModelScope.launch { downloadManager.retry(jobId) }

    fun retryFailedJobs() = viewModelScope.launch { downloadManager.retryFailed() }

    fun clearFinished() = viewModelScope.launch { downloadManager.clearDone() }

    fun pauseAll() = viewModelScope.launch { downloadManager.pauseAll() }

    fun resumeAll() = viewModelScope.launch { downloadManager.resumeAll() }

    // endregion

    // region Choose-version sheet

    fun openChoice(job: DownloadJob) {
        // Persisted candidates survive relaunch (run-12 wiring): show them
        // directly instead of re-matching, which would rescan YouTube.
        if (job.stage == DownloadStage.NeedsChoice && job.candidates.isNotEmpty()) {
            _state.update { current ->
                current.copy(
                    choiceJobId = job.id,
                    choiceLoading = false,
                    choiceMatch =
                        YtMatch(
                            best = job.candidates.firstOrNull(),
                            candidates = job.candidates,
                            confident = false,
                        ),
                    choiceSelectedVideoId = job.candidates.firstOrNull()?.videoId,
                    choicePasteUrl = "",
                )
            }
            return
        }
        _state.update {
            it.copy(
                choiceJobId = job.id,
                choiceLoading = true,
                choiceMatch = null,
                choiceSelectedVideoId = null,
                choicePasteUrl = "",
            )
        }
        viewModelScope.launch {
            val match =
                try {
                    youTubeMatcher.match(job.metadata)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
            if (_state.value.choiceJobId != job.id) return@launch
            if (match == null) {
                _state.update { it.copy(choiceLoading = false, choiceMatch = YtMatch()) }
                message(R.string.downloads_match_failed)
            } else {
                _state.update {
                    it.copy(
                        choiceLoading = false,
                        choiceMatch = match,
                        choiceSelectedVideoId = (match.best ?: match.candidates.firstOrNull())?.videoId,
                    )
                }
            }
        }
    }

    fun dismissChoice() {
        _state.update { it.copy(choiceJobId = null, choiceLoading = false, choiceMatch = null, choiceSelectedVideoId = null, choicePasteUrl = "") }
    }

    fun onChoiceSelected(videoId: String) = _state.update { it.copy(choiceSelectedVideoId = videoId) }

    fun onChoicePasteUrlChange(value: String) = _state.update { it.copy(choicePasteUrl = value) }

    fun confirmChoice() {
        val current = _state.value
        val jobId = current.choiceJobId ?: return
        val candidate = current.choiceMatch?.candidates?.firstOrNull { it.videoId == current.choiceSelectedVideoId } ?: return
        viewModelScope.launch {
            downloadManager.choose(jobId, candidate)
            message(R.string.downloads_queued_track)
        }
        dismissChoice()
    }

    fun confirmChoiceUrl() {
        val current = _state.value
        val jobId = current.choiceJobId ?: return
        val url = current.choicePasteUrl.trim()
        if (url.isEmpty()) return
        viewModelScope.launch {
            downloadManager.chooseUrl(jobId, url)
            message(R.string.downloads_queued_track)
        }
        dismissChoice()
    }

    fun skipChoice() {
        val jobId = _state.value.choiceJobId ?: return
        viewModelScope.launch { downloadManager.skip(jobId) }
        dismissChoice()
    }

    /** Direct preview stream for one candidate; the sheet owns the player that plays it for 15 seconds. */
    suspend fun previewUrl(videoId: String): String? =
        try {
            youTubeMatcher.previewStream(videoId)?.url ?: youTubeMatcher.audioStream(videoId)?.url
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            null
        }

    // endregion

    // region From-YouTube form

    fun onYtFieldChange(
        title: String? = null,
        artists: String? = null,
        album: String? = null,
        albumArtist: String? = null,
        composer: String? = null,
        year: String? = null,
        trackNumber: String? = null,
        genre: String? = null,
        coverUrl: String? = null,
    ) {
        _state.update { current ->
            current.copy(
                ytTitle = title ?: current.ytTitle,
                ytArtists = artists ?: current.ytArtists,
                ytAlbum = album ?: current.ytAlbum,
                ytAlbumArtist = albumArtist ?: current.ytAlbumArtist,
                ytComposer = composer ?: current.ytComposer,
                ytYear = year ?: current.ytYear,
                ytTrackNumber = trackNumber ?: current.ytTrackNumber,
                ytGenre = genre ?: current.ytGenre,
                ytCoverUrl = coverUrl ?: current.ytCoverUrl,
                // Editing the cover URL field supersedes a previously picked image.
                ytLocalCoverPath = if (coverUrl != null) null else current.ytLocalCoverPath,
            )
        }
    }

    fun onYtDestinationPicked(path: String) = _state.update { it.copy(ytOutputRoot = path) }

    fun resetYtDestination() = onYtDestinationPicked(downloadsLibraryRootPath())

    fun onYtCreateAlbumFolderChange(value: Boolean) = _state.update { it.copy(ytCreateAlbumFolder = value) }

    fun onYtCreateArtistFolderChange(value: Boolean) = _state.update { it.copy(ytCreateArtistFolder = value) }

    /**
     * Stores the picked cover immediately (preview) and copies it to a
     * bounded internal JPEG (run-12 wiring): the content URI grant dies with
     * the session, so tagging must read our own copy after a restart and
     * never an HTTP fetch of a `content://` URI.
     */
    fun onYtCoverPicked(uri: String?) {
        _state.update { it.copy(ytCoverUri = uri, ytLocalCoverPath = null) }
        if (uri.isNullOrBlank()) return
        viewModelScope.launch {
            val copied =
                withContext(Dispatchers.IO) {
                    runCatching { copyPickedCover(Uri.parse(uri)) }.getOrNull()
                }
            if (copied == null) {
                if (_state.value.ytCoverUri == uri) {
                    message(R.string.downloads_cover_pick_failed)
                }
            } else {
                _state.update { current ->
                    if (current.ytCoverUri == uri) current.copy(ytLocalCoverPath = copied) else current
                }
            }
        }
    }

    /** Copies a gallery pick into `filesDir/download_covers/` as a bounded JPEG; null on any failure. */
    private fun copyPickedCover(uri: Uri): String? {
        val bytes =
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_COVER_SOURCE_BYTES) return null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return null
        val dir = File(appContext.filesDir, LOCAL_COVERS_DIR_NAME).apply { mkdirs() }
        val target = File(dir, "cover-${System.currentTimeMillis()}.jpg")
        val isJpeg = bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        if (isJpeg) {
            target.writeBytes(bytes)
            return target.absolutePath
        }
        // PNG/WebP/etc.: downscale-sampled decode, re-encode as bounded JPEG.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_COVER_DIMENSION || bounds.outHeight / sample > MAX_COVER_DIMENSION) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap: Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        return try {
            FileOutputStream(target).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            if (target.length() > 0L) target.absolutePath else null
        } finally {
            bitmap.recycle()
        }
    }

    /** Metadata the form would enqueue right now (single builder for preview + enqueue). */
    private fun buildYouTubeMetadata(
        current: DownloadsUiState,
        resolution: YtUrlResolution,
    ): DownloadTrackMetadata {
        val artists =
            current.ytArtists
                .split(',', '/')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        val localCover = current.ytLocalCoverPath
        val root = current.ytOutputRoot.takeIf { it.isNotBlank() } ?: downloadsEffectiveRootPath()
        val built =
            resolution.suggestedMetadata.copy(
                title = current.ytTitle.trim(),
                artists = artists.ifEmpty { resolution.suggestedMetadata.artists },
                albumArtist = current.ytAlbumArtist.trim().ifBlank { null },
                composer = current.ytComposer.trim().ifBlank { null },
                album = current.ytAlbum.trim().ifBlank { null },
                year =
                    current.ytYear
                        .trim()
                        .toIntOrNull()
                        ?.takeIf { it > 0 },
                trackNumber =
                    current.ytTrackNumber
                        .trim()
                        .toIntOrNull()
                        ?.takeIf { it > 0 },
                genre = current.ytGenre.trim().ifBlank { null },
                // A picked cover travels as its internal copy, never as a content URI.
                coverUrl = if (localCover != null) null else current.ytCoverUrl.trim().ifBlank { null },
                localCoverPath = localCover,
                outputRootPath = root,
                createArtistFolder = current.ytCreateArtistFolder,
                createAlbumFolder = current.ytCreateAlbumFolder,
            )
        // YouTube jobs are never enrichment-merged, but record the edits like
        // catalog reviews do so the persisted job describes itself fully.
        return built.copy(editedFields = editedFieldsVs(resolution.suggestedMetadata, built))
    }

    /** Absolute output path preview via the shared pipeline rule (chosen root + layout). */
    fun ytFinalPathPreview(): String {
        val current = _state.value
        val resolution = current.youtubeResolution ?: return ""
        val root = current.ytOutputRoot.takeIf { it.isNotBlank() } ?: downloadsEffectiveRootPath()
        return DownloadOutputPaths.absolutePath(root, buildYouTubeMetadata(current, resolution))
    }

    fun enqueueYouTubeForm() {
        val current = _state.value
        val resolution = current.youtubeResolution ?: return
        if (current.ytTitle.trim().isEmpty()) return
        persistDownloadsDefaults(
            current.ytOutputRoot.takeIf { it.isNotBlank() } ?: downloadsEffectiveRootPath(),
            current.ytCreateArtistFolder,
            current.ytCreateAlbumFolder,
        )
        val metadata = buildYouTubeMetadata(current, resolution)
        withNoticeGate {
            viewModelScope.launch {
                downloadManager.enqueueYouTube(resolution.candidate.url, metadata)
                message(R.string.downloads_queued_track)
                // The link has been enqueued: drop the pending form state and
                // land on the queue (a later entry is the Downloads home).
                clearYouTubeForm(openQueue = true)
            }
        }
    }

    // endregion

    // region Recent playback

    /**
     * Plays a finished download by resolving its file in the library (the pipeline rescans each
     * finished folder, so the song is reachable by path). Reports through the callbacks.
     */
    fun playRecent(
        job: DownloadJob,
        onSong: (Song) -> Unit,
        onMissing: () -> Unit,
    ) {
        val path = job.outputPath
        if (path.isNullOrBlank()) {
            onMissing()
            return
        }
        viewModelScope.launch {
            val song =
                withContext(Dispatchers.IO) {
                    runCatching { songRepository.songByFilePath(path) }.getOrNull()
                }
            if (song == null || song == Song.emptySong) {
                onMissing()
            } else {
                onSong(song)
            }
        }
    }

    // endregion

    // region Presence tracking

    /**
     * (Re)subscribes to the library presence of [metas], replacing the previous
     * subscription set. Keys survive across pages so counts stay stable.
     */
    private fun trackPresence(metas: List<DownloadTrackMetadata>) {
        if (metas.isEmpty()) return
        // PERF-1: register the tracks with the manager's shared presence
        // computation and collect its map once, instead of one flow (and one
        // MediaStore/JSON recompute) per track.
        downloadManager.trackPresenceQueries(metas)
        trackOwned(metas)
        if (presenceJob?.isActive == true) return
        presenceJob =
            viewModelScope.launch {
                downloadManager.presenceByKey.collect { presence ->
                    _state.update { current -> current.copy(presence = presence) }
                }
            }
    }

    // endregion

    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ) {
        _messages.tryEmit(DownloadsUiMessage(resId, args.toList()))
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 350L
        private const val SNAPSHOT_DEBOUNCE_MS = 600L

        /** Picked-cover intake bounds (run-12 wiring): same 8 MiB ceiling as the cover fetch. */
        private const val MAX_COVER_SOURCE_BYTES = 8 * 1024 * 1024
        private const val MAX_COVER_DIMENSION = 1024
        private const val JPEG_QUALITY = 85

        /** Must match the pipeline's internal picked-cover directory name. */
        private const val LOCAL_COVERS_DIR_NAME = "download_covers"
    }
}

/** Stable presence/job-matching key of a track: ids first, then the title+artist pair. */
fun downloadsPresenceKey(metadata: DownloadTrackMetadata): String = metadata.downloadsPresenceKey()

/**
 * Job row to bind to a track in the search/detail lists: an active (or
 * choose-version) job wins; otherwise the latest failed job is returned so
 * the row offers Retry; cancelled/finished jobs are never treated as active.
 */
fun downloadsJobFor(
    metadata: DownloadTrackMetadata,
    jobs: List<DownloadJob>,
): DownloadJob? {
    fun matches(job: DownloadJob): Boolean {
        val other = job.metadata
        if (!metadata.deezerId.isNullOrBlank() && metadata.deezerId == other.deezerId) return true
        if (!metadata.spotifyId.isNullOrBlank() && metadata.spotifyId == other.spotifyId) return true
        if (!metadata.isrc.isNullOrBlank() && metadata.isrc == other.isrc) return true
        val artist = metadata.artists.firstOrNull().orEmpty()
        val otherArtist = other.artists.firstOrNull().orEmpty()
        return metadata.title.equals(other.title, ignoreCase = true) &&
            artist.equals(otherArtist, ignoreCase = true)
    }

    val matching = jobs.filter(::matches)
    if (matching.isEmpty()) return null
    val active = matching.firstOrNull { it.isDownloadsActive || it.stage == DownloadStage.NeedsChoice }
    if (active != null) return active
    return matching.lastOrNull { it.stage == DownloadStage.Failed } ?: matching.lastOrNull()
}

/** Jobs currently holding the progress strip / queue badge. */
val DownloadJob.isDownloadsActive: Boolean
    get() =
        stage == DownloadStage.Queued ||
            stage == DownloadStage.Matching ||
            stage == DownloadStage.Downloading ||
            stage == DownloadStage.Encoding ||
            stage == DownloadStage.Tagging ||
            stage == DownloadStage.Lyrics ||
            stage == DownloadStage.Verifying

private val YOUTUBE_SCHEMELESS_REGEX =
    Regex("(?i)^(?:www\\.|m\\.|music\\.)?(?:youtube\\.com|youtu\\.be|youtube-nocookie\\.com)(?:[/?#].*)?$")

/** Extracts the first http(s) URL token of a pasted/shared text, trimming trailing punctuation. */
fun extractDownloadUrl(raw: String): String? {
    val token =
        raw
            .split(Regex("\\s+"))
            .map { it.trimStart('(', '[', '{', '<', '"', '\'', '«') }
            .firstOrNull { candidate ->
                candidate.startsWith("http://", ignoreCase = true) ||
                    candidate.startsWith("https://", ignoreCase = true) ||
                    YOUTUBE_SCHEMELESS_REGEX.matches(candidate)
            }
            ?: return null
    val cleaned = token.trimEnd('.', ',', ';', ')', ']', '}', '>', '"', '\'', '»')
    if (cleaned.isBlank()) return null
    return if (cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true)) {
        cleaned
    } else {
        "https://$cleaned"
    }
}

fun isYouTubeLink(link: String): Boolean {
    val host = downloadLinkHost(link) ?: return false
    return host == "youtu.be" ||
        host == "youtube.com" ||
        host == "youtube-nocookie.com" ||
        host.endsWith(".youtube.com") ||
        host.endsWith(".youtube-nocookie.com")
}

private fun downloadLinkHost(link: String): String? {
    val trimmed = link.trim()
    if (trimmed.isEmpty()) return null
    val withoutScheme =
        trimmed
            .replaceFirst(Regex("(?i)^https?://"), "")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore('@')
            .substringBefore(':')
            .lowercase(Locale.ROOT)
    return withoutScheme.takeIf { it.contains('.') }
}

fun isCatalogLink(link: String): Boolean {
    val host = link.lowercase(Locale.ROOT)
    return "spotify" in host || "deezer" in host
}

private fun downloadsFeature(): DownloadsFeature? = runCatching { GlobalContext.getOrNull()?.get<DownloadsFeature>() }.getOrNull()

/** Whether [millis] falls on today's local calendar day (the queue "Finished today" section). */
fun downloadsIsToday(millis: Long): Boolean {
    if (millis <= 0L) return false
    val time = java.util.Calendar.getInstance()
    val target =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = millis }
    return time.get(java.util.Calendar.YEAR) == target.get(java.util.Calendar.YEAR) &&
        time.get(java.util.Calendar.DAY_OF_YEAR) == target.get(java.util.Calendar.DAY_OF_YEAR)
}

/** Duration-difference label of a candidate against the track it matches (null diff reads as same length). */
fun downloadsDurationDiffLabel(
    candidate: YtCandidate,
    trackDurationMs: Long,
): Int {
    if (candidate.durationMs <= 0L || trackDurationMs <= 0L) return 0
    return ((candidate.durationMs - trackDurationMs) / 1000L).toInt()
}
