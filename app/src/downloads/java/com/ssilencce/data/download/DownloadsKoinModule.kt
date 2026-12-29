package com.ssilencce.data.download

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * github/fdroid downloads wiring (run 12).
 *
 * The feature exists in these flavors: [WorkDownloadManager] is the real
 * pipeline, the matcher is the real NewPipe-backed implementation and the
 * transcoder is the real LAME encoder. The concrete [WorkDownloadManager]
 * type is bound alongside [DownloadManager] so [DownloadWorker] and
 * [DownloadActionReceiver] resolve the same singleton. The tag writer,
 * lyrics resolver and catalog live in src/main and are bound unconditionally
 * in MainModule (run-12 wiring), so the pipeline resolves them directly:
 * a missing binding fails fast at startup instead of failing every job.
 */
fun downloadsKoinModule() =
    module {
        single<DownloadsFeature> { AvailableDownloadsFeature }
        single<YouTubeMusicMatcher> { NewPipeYouTubeMusicMatcher(OkHttpDownloader(get())) }
        single<Mp3Transcoder> { LameMp3Transcoder() }
        single {
            WorkDownloadManager(
                context = androidContext(),
                jobDao = get(),
                lyricsStatusDao = get(),
                matcher = get(),
                transcoder = get(),
                tagWriter = get(),
                lyricsResolver = get(),
                catalog = get(),
                songRepository = get(),
                playlistRepository = get(),
            )
        } bind DownloadManager::class
    }

private object AvailableDownloadsFeature : DownloadsFeature {
    override val isAvailable: Boolean = true
}
