/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.download

import android.util.Log
import com.ssilencce.core.model.download.AudioStreamInfo
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.YtCandidate
import com.ssilencce.core.model.download.YtMatch
import com.ssilencce.core.model.download.YtUrlResolution
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.services.youtube.YoutubeJavaScriptPlayerManager
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * [YouTubeMusicMatcher] backed by NewPipeExtractor (github/fdroid downloads source set only).
 *
 * Matching follows the run-12 brief (guide section 2):
 * 1. If [DownloadTrackMetadata.youtubeMusicUrl] is set (song.link cross-link), fetch that
 *    video and verify its duration against the metadata (±10 s). When it verifies, that
 *    candidate is the confident best and no search is issued.
 * 2. Otherwise search YouTube Music for `"<artists> - <title>"` with the Songs filter first
 *    (official audio results, flagged `isSong`), then the Videos filter, and by ISRC when
 *    present. Candidates are scored by title similarity, artist match and duration closeness
 *    (±10 s window), with a small bonus for Song results. The result is confident only when
 *    the best score clears [CONFIDENT_SCORE], the title similarity is not low, and the
 *    duration differs by at most 10 s; otherwise the top three candidates are returned for
 *    the user to choose from.
 *
 * [YtMatch.candidates] is sorted by descending score and its first element is also
 * [YtMatch.best]. Failures degrade to an empty [YtMatch] / null (never thrown), so the
 * pipeline can mark the job failed or not confident instead of crashing; coroutine
 * cancellation is rethrown. All extractor calls are blocking and run on bounded
 * daemon threads (see `boundedCall`): a call that exceeds its deadline fails
 * with [YouTubeMatchTimeoutException] instead of pinning the job forever.
 */
class NewPipeYouTubeMusicMatcher(
    private val downloader: Downloader,
) : YouTubeMusicMatcher {
    @Volatile
    private var initialized = false

    private val streamInfoCache =
        object : LinkedHashMap<String, StreamInfo>(4, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, StreamInfo>,
            ): Boolean = size > MAX_CACHED_STREAM_INFOS
        }

    override suspend fun match(metadata: DownloadTrackMetadata): YtMatch = boundedCall(MATCH_TIMEOUT_MS) { matchBlocking(metadata) }

    override suspend fun resolveUrl(url: String): YtUrlResolution? = boundedCall(RESOLVE_TIMEOUT_MS) { resolveUrlBlocking(url) }

    override suspend fun audioStream(videoId: String): AudioStreamInfo? = boundedCall(STREAM_TIMEOUT_MS) { pickBestAudioStream(videoId, forceRefresh = true) }

    override suspend fun previewStream(videoId: String): AudioStreamInfo? = boundedCall(STREAM_TIMEOUT_MS) { pickBestAudioStream(videoId, forceRefresh = false) }

    override fun clearExtractionCache() {
        synchronized(streamInfoCache) {
            streamInfoCache.clear()
        }
        runCatching { YoutubeJavaScriptPlayerManager.clearAllCaches() }
            .onFailure { error -> Log.w(TAG, "Could not clear the NewPipe player caches", error) }
    }

    /**
     * Runs a blocking extractor call on a daemon thread and gives up after
     * [timeoutMs]: coroutine cancellation alone cannot interrupt a thread
     * stuck in the extractor (socket reads are bounded by the downloader
     * timeouts, but the Rhino JS-challenge solver is pure CPU), so the caller
     * is released with [YouTubeMatchTimeoutException] while the rogue thread
     * is interrupted and abandoned. The wait runs on [Dispatchers.IO] so a
     * link resolution started from the UI never blocks the main thread; sliced
     * waits keep caller cancellation responsive in the meantime.
     */
    private suspend fun <T> boundedCall(
        timeoutMs: Long,
        block: () -> T,
    ): T =
        withContext(Dispatchers.IO) {
            val future: Future<T> = MATCH_EXECUTOR.submit(Callable { block() })
            val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
            while (true) {
                try {
                    val remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime())
                    if (remainingMs <= 0L) {
                        future.cancel(true)
                        throw YouTubeMatchTimeoutException("YouTube extractor call exceeded ${timeoutMs}ms")
                    }
                    return@withContext future.get(minOf(remainingMs, POLL_SLICE_MS), TimeUnit.MILLISECONDS)
                } catch (timeout: TimeoutException) {
                    try {
                        currentCoroutineContext().ensureActive()
                    } catch (cancellation: CancellationException) {
                        future.cancel(true)
                        throw cancellation
                    }
                } catch (interrupted: InterruptedException) {
                    future.cancel(true)
                    throw CancellationException("Interrupted while waiting for the YouTube extractor").apply { initCause(interrupted) }
                } catch (execution: ExecutionException) {
                    throw execution.cause ?: execution
                }
            }
            @Suppress("UNREACHABLE_CODE")
            throw IllegalStateException("unreachable")
        }

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(downloader, Localization.fromLocale(Locale.getDefault()))
                initialized = true
            }
        }
    }

    // region matching

    private fun matchBlocking(metadata: DownloadTrackMetadata): YtMatch {
        ensureInitialized()
        val pool = mutableListOf<ScoredCandidate>()

        // song.link fast path: a cross-linked YouTube Music URL for the same recording.
        val linkedUrl = metadata.youtubeMusicUrl?.takeIf { it.isNotBlank() }
        val linkedVideoId = linkedUrl?.let { YouTubeUrlParser.extractVideoId(it) }
        if (linkedUrl != null && linkedVideoId != null) {
            try {
                val info = streamInfo(linkedVideoId)
                val candidate =
                    candidateFromStreamInfo(
                        info = info,
                        videoId = linkedVideoId,
                        url = YouTubeUrlParser.canonicalMusicUrl(linkedVideoId),
                        isSong = isSongHeuristic(info, linkedUrl),
                    )
                val scored = scoreCandidate(metadata, candidate)
                val diffMs = scored.durationDiffMs
                if (diffMs != null && diffMs <= CONFIDENT_DURATION_TOLERANCE_MS) {
                    // Duration verified against the catalog entry: trust the cross-link
                    // even when titles differ (e.g. transliterations), per the brief.
                    val trusted =
                        scored.copy(candidate = scored.candidate.copy(score = maxOf(scored.candidate.score, 0.9f)))
                    return YtMatch(best = trusted.candidate, candidates = listOf(trusted.candidate), confident = true)
                }
                if (diffMs == null && scored.titleSimilarity >= MIN_TITLE_SIMILARITY) {
                    return YtMatch(
                        best = scored.candidate,
                        candidates = listOf(scored.candidate),
                        confident = true,
                    )
                }
                pool += scored
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Linked YouTube Music URL extraction failed for $linkedVideoId", e)
                // Fall through to search below.
            }
        }

        val mainQuery = mainQuery(metadata)
        pool +=
            search(mainQuery, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS, isSong = true)
                .map { scoreCandidate(metadata, it) }
        if (bestOf(pool)?.let { isConfident(it) } == true) {
            return buildMatch(pool)
        }

        pool +=
            search(mainQuery, YoutubeSearchQueryHandlerFactory.MUSIC_VIDEOS, isSong = false)
                .map { scoreCandidate(metadata, it) }

        val isrc = metadata.isrc?.trim().orEmpty()
        if (isrc.isNotBlank()) {
            pool +=
                search(isrc, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS, isSong = true)
                    .map { scoreCandidate(metadata, it) }
        }

        if (pool.isEmpty()) {
            pool +=
                search(metadata.title, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS, isSong = true)
                    .map { scoreCandidate(metadata, it) }
        }
        return buildMatch(pool)
    }

    private fun buildMatch(pool: List<ScoredCandidate>): YtMatch {
        val top =
            pool
                .groupBy { it.candidate.videoId }
                .values
                .map { group -> group.maxWithOrNull(compareBy<ScoredCandidate> { it.candidate.score }.thenBy { it.candidate.isSong }) }
                .filterNotNull()
                .sortedByDescending { it.candidate.score }
                .take(MAX_CANDIDATES)
        val best = top.firstOrNull()
        return YtMatch(
            best = best?.candidate,
            candidates = top.map { it.candidate },
            confident = best != null && isConfident(best),
        )
    }

    private fun bestOf(pool: List<ScoredCandidate>): ScoredCandidate? = pool.maxByOrNull { it.candidate.score }

    private fun isConfident(scored: ScoredCandidate): Boolean {
        val diffMs = scored.durationDiffMs
        return scored.candidate.score >= CONFIDENT_SCORE &&
            scored.titleSimilarity >= MIN_TITLE_SIMILARITY &&
            (diffMs == null || diffMs <= CONFIDENT_DURATION_TOLERANCE_MS)
    }

    private fun mainQuery(metadata: DownloadTrackMetadata): String {
        val artists =
            metadata.artists.filter { it.isNotBlank() }.ifEmpty {
                listOfNotNull(metadata.albumArtist?.takeIf { it.isNotBlank() })
            }
        return if (artists.isEmpty()) metadata.title else "${artists.joinToString(", ")} - ${metadata.title}"
    }

    private fun search(
        query: String,
        contentFilter: String,
        isSong: Boolean,
    ): List<YtCandidate> {
        ensureInitialized()
        return try {
            val factory = YoutubeSearchQueryHandlerFactory.getInstance()
            val handler = factory.fromQuery(query, listOf(contentFilter), null)
            val extractor = ServiceList.YouTube.getSearchExtractor(handler)
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { item -> candidateFromItem(item, isSong) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "YouTube search failed (filter=$contentFilter)", e)
            emptyList()
        }
    }

    // endregion

    // region scoring

    private data class ScoredCandidate(
        val candidate: YtCandidate,
        val titleSimilarity: Float,
        /** Absolute duration difference in ms, or null when either side is unknown. */
        val durationDiffMs: Long?,
    )

    private fun scoreCandidate(
        metadata: DownloadTrackMetadata,
        candidate: YtCandidate,
    ): ScoredCandidate {
        val titleSimilarity = titleSimilarity(metadata.title, candidate.title)
        val artistScore = artistMatch(metadata, candidate)
        val durationDiffMs =
            if (metadata.durationMs > 0 && candidate.durationMs > 0) {
                kotlin.math.abs(metadata.durationMs - candidate.durationMs)
            } else {
                null
            }
        val durationScore = durationScore(durationDiffMs)
        val score =
            (TITLE_WEIGHT * titleSimilarity + ARTIST_WEIGHT * artistScore + DURATION_WEIGHT * durationScore)
                .plus(if (candidate.isSong) SONG_BONUS else 0f)
                .coerceIn(0f, 1f)
        return ScoredCandidate(
            candidate = candidate.copy(score = (score * 1000).toInt() / 1000f),
            titleSimilarity = titleSimilarity,
            durationDiffMs = durationDiffMs,
        )
    }

    private fun durationScore(diffMs: Long?): Float {
        if (diffMs == null) return 0.5f
        val diffSec = diffMs / 1000f
        return when {
            diffSec <= 2f -> 1f
            diffSec <= 5f -> 0.9f
            diffSec <= 10f -> 0.75f
            diffSec <= 15f -> 0.45f
            diffSec <= 30f -> 0.2f
            else -> maxOf(0f, 0.2f - (diffSec - 30f) / 300f)
        }
    }

    private fun titleSimilarity(
        expectedTitle: String,
        candidateTitle: String,
    ): Float {
        val expected = tokens(expectedTitle)
        if (expected.isEmpty()) return 0f
        val cleaned = cleanCandidateTitle(candidateTitle)
        val variants =
            buildList {
                add(cleaned)
                val lastDash = cleaned.lastIndexOf(" - ")
                if (lastDash >= 0) add(cleaned.substring(lastDash + 3))
                add(candidateTitle)
            }
        return variants.maxOf { dice(expected, tokens(it)) }
    }

    private fun artistMatch(
        metadata: DownloadTrackMetadata,
        candidate: YtCandidate,
    ): Float {
        val artists =
            metadata.artists.filter { it.isNotBlank() }.ifEmpty {
                listOfNotNull(metadata.albumArtist?.takeIf { it.isNotBlank() })
            }
        if (artists.isEmpty()) return 0.5f
        val haystack = tokens("${candidate.title} ${candidate.channel.orEmpty()}")
        if (haystack.isEmpty()) return 0f
        val matched =
            artists.count { artist ->
                val artistTokens = tokens(artist)
                artistTokens.isNotEmpty() && haystack.containsAll(artistTokens.toSet())
            }
        return matched.toFloat() / artists.size
    }

    /** Dice coefficient over token multisets. */
    private fun dice(
        a: List<String>,
        b: List<String>,
    ): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val remaining = b.groupingBy { it }.eachCount().toMutableMap()
        var intersection = 0
        for (token in a) {
            val count = remaining[token] ?: 0
            if (count > 0) {
                intersection++
                remaining[token] = count - 1
            }
        }
        return 2f * intersection / (a.size + b.size)
    }

    private fun cleanCandidateTitle(raw: String): String {
        var title = raw.trim()
        title = title.replace(Regex("\\s*\\[.*]\\s*"), " ")
        title = title.replace(Regex("\\s*\\([^()]*\\)\\s*"), " ")
        title =
            title.replace(
                Regex("(?i)\\s*[-–—]\\s*(official.*|lyric.*|audio.*|music video.*|visualizer.*)$"),
                "",
            )
        return title.replace(Regex("\\s+"), " ").trim()
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val withoutMarks = decomposed.replace(Regex("\\p{Mn}+"), "")
        return withoutMarks
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokens(text: String): List<String> {
        val all = normalize(text).split(" ").filter { it.isNotEmpty() }
        val filtered = all.filterNot { it in STOPWORDS }
        return filtered.ifEmpty { all }
    }

    // endregion

    // region resolveUrl

    private fun resolveUrlBlocking(url: String): YtUrlResolution? {
        val trimmed = url.trim()
        val videoId = YouTubeUrlParser.extractVideoId(trimmed) ?: return null
        val info =
            try {
                streamInfo(videoId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not resolve YouTube link for video $videoId", e)
                return null
            }
        val rawTitle = info.name?.trim().orEmpty()
        if (rawTitle.isEmpty()) return null

        val candidateUrl =
            if (trimmed.contains("music.youtube.com", ignoreCase = true)) {
                YouTubeUrlParser.canonicalMusicUrl(videoId)
            } else {
                YouTubeUrlParser.canonicalWatchUrl(videoId)
            }
        val candidate =
            candidateFromStreamInfo(
                info = info,
                videoId = videoId,
                url = candidateUrl,
                isSong = isSongHeuristic(info, trimmed),
            ).copy(score = 1f)

        val cleaned = cleanCandidateTitle(rawTitle)
        val dashIndex = cleaned.indexOf(" - ")
        val artistFromTitle =
            if (dashIndex > 0) cleaned.substring(0, dashIndex).trim().takeIf { it.isNotBlank() } else null
        val suggestedTitle =
            if (artistFromTitle != null && cleaned.substring(dashIndex + 3).isNotBlank()) {
                cleaned.substring(dashIndex + 3).trim()
            } else {
                cleaned
            }
        val channelArtist =
            info.uploaderName
                ?.trim()
                ?.removeSuffix(" - Topic")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        val artists =
            when {
                artistFromTitle != null -> {
                    artistFromTitle
                        .split(Regex("\\s*(?:&|,)\\s*"))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                }

                channelArtist != null -> {
                    listOf(channelArtist)
                }

                else -> {
                    emptyList()
                }
            }
        val year =
            try {
                info.uploadDate?.offsetDateTime()?.year
            } catch (e: Exception) {
                null
            }
        val suggested =
            DownloadTrackMetadata(
                title = suggestedTitle.ifBlank { rawTitle },
                artists = artists,
                albumArtist = channelArtist ?: artists.firstOrNull(),
                year = year,
                coverUrl = squareCoverUrl(largestThumbnailUrl(info.thumbnails)),
                youtubeMusicUrl = YouTubeUrlParser.canonicalMusicUrl(videoId),
                durationMs = candidate.durationMs,
            )
        return YtUrlResolution(candidate = candidate, suggestedMetadata = suggested)
    }

    /**
     * Rewrites a googleusercontent thumbnail URL to a square size. `i.ytimg.com` watch
     * thumbnails have no server-side square-crop variant, so they are returned unchanged
     * (callers center-crop when displaying/embedding).
     */
    private fun squareCoverUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return Regex("=w\\d+-h\\d+").replace(url, "=w720-h720")
    }

    // endregion

    // region streams

    private fun pickBestAudioStream(
        videoIdOrUrl: String,
        forceRefresh: Boolean,
    ): AudioStreamInfo? {
        val videoId = YouTubeUrlParser.extractVideoId(videoIdOrUrl) ?: return null
        val info =
            try {
                streamInfo(videoId, forceRefresh = forceRefresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not extract audio streams for video $videoId", e)
                return null
            }
        val best =
            info.audioStreams
                .filter { stream -> stream.isUrl && !stream.url.isNullOrBlank() }
                .filter { stream ->
                    stream.deliveryMethod == null || stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }.minWithOrNull(
                    compareBy<AudioStream> { formatRank(it.format) }.thenByDescending { it.bitrate },
                )
                ?: return null
        val streamUrl = best.url ?: return null
        // Real extractor size/duration: the size bounds and verifies the
        // download, the duration is the pre-encoding completeness check.
        val extractorLength = best.itagItem?.contentLength?.takeIf { it > 0L }
        val streamDurationMs = info.duration.takeIf { it > 0L }?.times(1000L) ?: 0L
        return AudioStreamInfo(
            url = streamUrl,
            mimeType = best.format?.mimeType ?: "audio/mp4",
            bitrate = if (best.bitrate > 0) best.bitrate else 0,
            contentLength = extractorLength,
            headers = emptyMap(),
            durationMs = streamDurationMs,
        )
    }

    private fun formatRank(format: MediaFormat?): Int =
        when (format) {
            MediaFormat.M4A -> 0
            MediaFormat.OPUS -> 1
            MediaFormat.WEBMA_OPUS -> 2
            MediaFormat.WEBMA -> 3
            MediaFormat.MP3 -> 4
            MediaFormat.OGG -> 5
            MediaFormat.MPEG_4 -> 6
            else -> 7
        }

    // endregion

    // region StreamInfo helpers

    private fun streamInfo(
        videoId: String,
        forceRefresh: Boolean = false,
        allowRetry: Boolean = true,
    ): StreamInfo {
        ensureInitialized()
        if (!forceRefresh) {
            synchronized(streamInfoCache) {
                streamInfoCache[videoId]?.let { return it }
            }
        }
        val info =
            try {
                StreamInfo.getInfo(ServiceList.YouTube, YouTubeUrlParser.canonicalWatchUrl(videoId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "YouTube stream extraction failed for video $videoId", e)
                if (!allowRetry) throw e
                clearExtractionCache()
                return streamInfo(videoId, forceRefresh = true, allowRetry = false)
            }
        synchronized(streamInfoCache) {
            streamInfoCache[videoId] = info
        }
        return info
    }

    private fun candidateFromItem(
        item: StreamInfoItem,
        isSong: Boolean,
    ): YtCandidate? {
        val videoId = YouTubeUrlParser.extractVideoId(item.url ?: return null) ?: return null
        val title = item.name?.trim().orEmpty()
        if (title.isEmpty()) return null
        return YtCandidate(
            videoId = videoId,
            url = item.url,
            title = title,
            channel = item.uploaderName,
            durationMs = if (item.duration > 0) item.duration * 1000 else 0L,
            isSong = isSong,
            score = 0f,
            thumbnailUrl = largestThumbnailUrl(item.thumbnails),
        )
    }

    private fun candidateFromStreamInfo(
        info: StreamInfo,
        videoId: String,
        url: String,
        isSong: Boolean,
    ): YtCandidate =
        YtCandidate(
            videoId = videoId,
            url = url,
            title =
                info.name
                    ?.trim()
                    .orEmpty()
                    .ifBlank { videoId },
            channel = info.uploaderName,
            durationMs = if (info.duration > 0) info.duration * 1000 else 0L,
            isSong = isSong,
            score = 0f,
            thumbnailUrl = largestThumbnailUrl(info.thumbnails),
        )

    private fun largestThumbnailUrl(images: List<org.schabi.newpipe.extractor.Image>?): String? =
        images
            ?.maxWithOrNull(compareBy<org.schabi.newpipe.extractor.Image> { it.width }.thenBy { it.height })
            ?.url

    /**
     * StreamInfo carries no Song/Video flag, so the fast-path/resolve heuristics are: the
     * extractor description credits the label ("Provided to YouTube by …"), the uploader is
     * an auto-generated "Artist - Topic" channel, or the source URL was a YouTube Music URL.
     * Search results do not use this: they are tagged by the search filter that produced them.
     */
    private fun isSongHeuristic(
        info: StreamInfo,
        sourceUrl: String,
    ): Boolean {
        val description = info.description?.content.orEmpty()
        val uploader = info.uploaderName.orEmpty()
        return description.contains("Provided to YouTube by", ignoreCase = true) ||
            uploader.endsWith(" - Topic") ||
            sourceUrl.contains("music.youtube.com")
    }

    // endregion

    companion object {
        private const val TAG = "YouTubeMatcher"
        private const val MAX_CACHED_STREAM_INFOS = 4
        private const val MAX_CANDIDATES = 3
        private const val CONFIDENT_SCORE = 0.75f
        private const val MIN_TITLE_SIMILARITY = 0.55f
        private const val CONFIDENT_DURATION_TOLERANCE_MS = 10_000L
        private const val TITLE_WEIGHT = 0.45f
        private const val ARTIST_WEIGHT = 0.25f
        private const val DURATION_WEIGHT = 0.30f
        private const val SONG_BONUS = 0.03f
        private val STOPWORDS =
            setOf(
                "the",
                "a",
                "an",
                "and",
                "de",
                "la",
                "el",
                "los",
                "las",
                "un",
                "una",
                "y",
                "e",
                "o",
                "of",
                "to",
                "in",
                "on",
                "feat",
                "ft",
                "featuring",
            )
    }
}

/**
 * Daemon pool for bounded extractor calls (see `boundedCall` in the matcher).
 * Cached so a caller abandoned after a timeout never starves later calls; a
 * thread stuck in the extractor's JS solver leaks until process end, which
 * only the already-failed job paid for. Top-level (not a companion property)
 * so the lint analyzer's property-backing-field pass stays in well-trodden
 * territory.
 */
private val MATCH_EXECUTOR =
    Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "download-matcher").apply { isDaemon = true }
    }

private const val POLL_SLICE_MS = 250L

/** Whole-match bound: up to four search rounds plus JS-challenge solving. */
private const val MATCH_TIMEOUT_MS = 180_000L
private const val RESOLVE_TIMEOUT_MS = 120_000L
private const val STREAM_TIMEOUT_MS = 120_000L

/**
 * A bounded extractor call exceeded its deadline (see the matcher docs).
 * Always a plain [Exception] — never a cancellation — so callers route it
 * through their normal failure handling instead of treating the job as
 * interrupted-and-resumable.
 */
internal class YouTubeMatchTimeoutException(
    message: String,
) : Exception(message)
