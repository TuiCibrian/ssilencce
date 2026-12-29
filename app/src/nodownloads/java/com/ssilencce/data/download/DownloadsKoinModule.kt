package com.ssilencce.data.download

import com.ssilencce.core.model.download.AudioStreamInfo
import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LibraryPresence
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.core.model.download.YtMatch
import com.ssilencce.core.model.download.YtUrlResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.dsl.module
import java.io.File

/**
 * playstore downloads wiring (run 12 wave 0).
 *
 * The feature does not exist in this flavor: [DownloadsFeature.isAvailable] is
 * false so UI entry points stay hidden, and the no-op bindings keep injection
 * safe if anything still asks for them.
 */
fun downloadsKoinModule() =
    module {
        single<DownloadsFeature> { UnavailableDownloadsFeature }
        single<YouTubeMusicMatcher> { NoOpYouTubeMusicMatcher }
        single<Mp3Transcoder> { NoOpMp3Transcoder }
        single<DownloadManager> { NoOpDownloadManager }
    }

private object UnavailableDownloadsFeature : DownloadsFeature {
    override val isAvailable: Boolean = false
}

private object NoOpYouTubeMusicMatcher : YouTubeMusicMatcher {
    override suspend fun match(metadata: DownloadTrackMetadata): YtMatch = YtMatch()

    override suspend fun resolveUrl(url: String): YtUrlResolution? = null

    override suspend fun audioStream(videoId: String): AudioStreamInfo? = null

    override suspend fun previewStream(videoId: String): AudioStreamInfo? = null
}

private object NoOpMp3Transcoder : Mp3Transcoder {
    override suspend fun transcode(
        input: File,
        output: File,
        onProgress: (Float) -> Unit,
    ): Boolean = false
}

private object NoOpDownloadManager : DownloadManager {
    override val jobs: Flow<List<DownloadJob>> = flowOf(emptyList())
    override val recent: Flow<List<DownloadJob>> = flowOf(emptyList())

    override suspend fun enqueue(
        collection: DownloadCollection,
        createPlaylist: Boolean,
    ) = Unit

    override suspend fun enqueueTrack(metadata: DownloadTrackMetadata) = Unit

    override suspend fun enqueueYouTube(
        url: String,
        metadata: DownloadTrackMetadata,
    ) = Unit

    override suspend fun choose(
        jobId: String,
        candidate: YtCandidate,
    ) = Unit

    override suspend fun chooseUrl(
        jobId: String,
        url: String,
    ) = Unit

    override suspend fun skip(jobId: String) = Unit

    override suspend fun cancel(jobId: String) = Unit

    override suspend fun retry(jobId: String) = Unit

    override suspend fun retryFailed() = Unit

    override suspend fun clearDone() = Unit

    override suspend fun pauseAll() = Unit

    override suspend fun resumeAll() = Unit

    override suspend fun reconcileActiveStages() = Unit

    override fun presence(metadata: DownloadTrackMetadata): Flow<LibraryPresence> = flowOf(LibraryPresence.Missing)

    override val presenceByKey: Flow<Map<String, LibraryPresence>> = flowOf(emptyMap())

    override fun trackPresenceQueries(metadatas: List<DownloadTrackMetadata>) = Unit
}
