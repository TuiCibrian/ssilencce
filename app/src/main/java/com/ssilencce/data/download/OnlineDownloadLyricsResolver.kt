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

import android.util.Log
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.data.remote.lyrics.model.LRCLibResponse
import com.ssilencce.util.Constants.USER_AGENT
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.http.userAgent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import kotlin.math.abs

/**
 * [DownloadLyricsResolver] implementing the run-12 resolution order:
 * LRCLIB `/api/get` (artist/track/album/duration), then LRCLIB `/api/search`
 * with the closest duration within ±2 s, then NetEase. Deezer lyrics are
 * not used: the public Deezer API exposes no lyrics without a user login.
 *
 * Synced or instrumental results stop the chain; the first plain-only
 * result is kept as a fallback while later providers may still upgrade it
 * to synced. Without Whisper in this run a plain-only result maps to
 * [LyricsStatus.Unsynced], "providers answered but nothing found" to
 * [LyricsStatus.None] and "every provider unreachable" to
 * [LyricsStatus.Error].
 */
class OnlineDownloadLyricsResolver(
    private val client: HttpClient,
) : DownloadLyricsResolver {
    override suspend fun resolve(metadata: DownloadTrackMetadata): LyricsResult =
        withContext(Dispatchers.IO) {
            val artist = metadata.artists.firstOrNull { it.isNotBlank() } ?: metadata.albumArtist?.takeIf { it.isNotBlank() } ?: ""
            var responded = false
            var plainFallback: String? = null

            fun accept(result: LyricsResult?): Boolean {
                if (result == null) {
                    return false
                }
                return when (result.status) {
                    LyricsStatus.Synced, LyricsStatus.Instrumental -> {
                        true
                    }

                    LyricsStatus.Unsynced -> {
                        if (plainFallback == null) {
                            plainFallback = result.lrcText
                        }
                        false
                    }

                    else -> {
                        false
                    }
                }
            }

            if (artist.isNotBlank()) {
                val get = lrclibGet(artist, metadata)
                responded = responded || get.responded
                if (accept(get.result)) {
                    return@withContext get.result!!
                }
            }
            val search = lrclibSearch(artist, metadata)
            responded = responded || search.responded
            if (accept(search.result)) {
                return@withContext search.result!!
            }
            val netEase = netEaseLyrics(artist, metadata)
            responded = responded || netEase.responded
            if (accept(netEase.result)) {
                return@withContext netEase.result!!
            }
            plainFallback?.let { LyricsResult(it, LyricsStatus.Unsynced) }
                ?: LyricsResult(null, if (responded) LyricsStatus.None else LyricsStatus.Error)
        }

    override suspend fun embed(
        mp3: File,
        lrcFile: File,
        lrcText: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (!mp3.exists()) {
                    return@withContext false
                }
                val fileText = if (lrcFile.exists()) lrcFile.readText(Charsets.UTF_8) else null
                if (fileText != lrcText) {
                    lrcFile.parentFile?.mkdirs()
                    lrcFile.writeText(lrcText, Charsets.UTF_8)
                }
                val preserved =
                    Id3v23TagCodec.readTag(mp3)?.frames?.filterNot { it.id == "USLT" || it.id == "SYLT" } ?: emptyList()
                val frames =
                    preserved +
                        Id3v23TagCodec.Frame("USLT", Id3v23TagCodec.usltBody(lrcText)) +
                        Id3v23TagCodec.Frame("SYLT", Id3v23TagCodec.syltBody(lrcText))
                Id3v23TagCodec.replaceTag(mp3, frames)

                val parsed = Id3v23TagCodec.readTag(mp3) ?: return@withContext false
                val uslt = parsed.frames.firstOrNull { it.id == "USLT" }?.let { Id3v23TagCodec.parseUslt(it.body) }
                val sylt = parsed.frames.firstOrNull { it.id == "SYLT" }?.let { Id3v23TagCodec.parseSylt(it.body) }
                uslt?.text == lrcText &&
                    sylt?.encoding == 3 &&
                    sylt.language == "XXX" &&
                    sylt.timestampFormat == 2 &&
                    sylt.contentType == 1 &&
                    sylt.entries == Id3v23TagCodec.syltEntriesFor(lrcText) &&
                    lrcFile.readText(Charsets.UTF_8) == lrcText
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                Log.w(TAG, "Failed to embed lyrics into ${mp3.path}", throwable)
                false
            }
        }

    // -- LRCLIB --------------------------------------------------------------

    private suspend fun lrclibGet(
        artist: String,
        metadata: DownloadTrackMetadata,
    ): ProviderOutcome {
        val response =
            runProvider("LRCLIB get") {
                client.get(LRCLIB_GET_URL) {
                    userAgent(USER_AGENT)
                    requestTimeouts()
                    parameter("artist_name", artist)
                    parameter("track_name", metadata.title)
                    metadata.album?.takeIf { it.isNotBlank() }?.let { parameter("album_name", it) }
                    if (metadata.durationMs > 0) {
                        parameter("duration", metadata.durationMs / 1_000)
                    }
                }
            } ?: return ProviderOutcome(null, responded = false)
        if (response.status == HttpStatusCode.NotFound) {
            return ProviderOutcome(null, responded = true)
        }
        if (!response.status.isSuccess()) {
            return ProviderOutcome(null, responded = false)
        }
        val body =
            runProvider("LRCLIB get body") { response.body<LRCLibResponse>() }
                ?: return ProviderOutcome(null, responded = true)
        return ProviderOutcome(lrclibResultOf(body), responded = true)
    }

    private suspend fun lrclibSearch(
        artist: String,
        metadata: DownloadTrackMetadata,
    ): ProviderOutcome {
        val query = if (artist.isBlank()) metadata.title else "$artist ${metadata.title}"
        val response =
            runProvider("LRCLIB search") {
                client.get(LRCLIB_SEARCH_URL) {
                    userAgent(USER_AGENT)
                    requestTimeouts()
                    parameter("q", query)
                }
            } ?: return ProviderOutcome(null, responded = false)
        if (!response.status.isSuccess()) {
            return ProviderOutcome(null, responded = false)
        }
        val results =
            runProvider("LRCLIB search body") { response.body<List<LRCLibResponse>>() }
                ?: return ProviderOutcome(null, responded = true)
        val chosen = pickByDuration(results, metadata)
        return ProviderOutcome(chosen?.let { lrclibResultOf(it) }, responded = true)
    }

    private fun pickByDuration(
        results: List<LRCLibResponse>,
        metadata: DownloadTrackMetadata,
    ): LRCLibResponse? {
        if (results.isEmpty()) {
            return null
        }
        if (metadata.durationMs <= 0) {
            return results.firstOrNull { it.instrumental || !it.syncedLyrics.isNullOrBlank() }
                ?: results.firstOrNull { !it.plainLyrics.isNullOrBlank() }
                ?: results.first()
        }
        val targetSeconds = metadata.durationMs / 1_000.0
        return results
            .map { it to abs(it.durationInSeconds - targetSeconds) }
            .filter { (_, diff) -> diff <= MAX_DURATION_DIFF_SECONDS }
            .minByOrNull { (_, diff) -> diff }
            ?.first
    }

    private fun lrclibResultOf(response: LRCLibResponse): LyricsResult? =
        when {
            response.instrumental -> {
                LyricsResult(INSTRUMENTAL_LRC, LyricsStatus.Instrumental)
            }

            !response.syncedLyrics.isNullOrBlank() && TIMESTAMP_REGEX.containsMatchIn(response.syncedLyrics) -> {
                LyricsResult(response.syncedLyrics, LyricsStatus.Synced)
            }

            !response.plainLyrics.isNullOrBlank() -> {
                LyricsResult(response.plainLyrics, LyricsStatus.Unsynced)
            }

            !response.syncedLyrics.isNullOrBlank() -> {
                LyricsResult(response.syncedLyrics, LyricsStatus.Unsynced)
            }

            else -> {
                null
            }
        }

    // -- NetEase ---------------------------------------------------------------

    private suspend fun netEaseLyrics(
        artist: String,
        metadata: DownloadTrackMetadata,
    ): ProviderOutcome {
        val keywords = if (artist.isBlank()) metadata.title else "$artist ${metadata.title}"
        val search =
            runProvider("NetEase search") {
                client.get(NETEASE_SEARCH_URL) {
                    userAgent(NETEASE_USER_AGENT)
                    header("Referer", NETEASE_REFERER)
                    requestTimeouts()
                    parameter("s", keywords)
                    parameter("type", 1)
                    parameter("limit", 10)
                    parameter("offset", 0)
                }
            } ?: return ProviderOutcome(null, responded = false)
        if (!search.status.isSuccess()) {
            return ProviderOutcome(null, responded = false)
        }
        val searchBody =
            runProvider("NetEase search body") { search.body<JsonObject>() }
                ?: return ProviderOutcome(null, responded = true)
        val songs =
            runCatching {
                searchBody["result"]
                    ?.jsonObject
                    ?.get("songs")
                    ?.jsonArray
                    .orEmpty()
            }.getOrElse { emptyList() }
        val chosenId = pickNetEaseSongId(songs, metadata) ?: return ProviderOutcome(null, responded = true)

        val lyricResponse =
            runProvider("NetEase lyric") {
                client.get(NETEASE_LYRIC_URL) {
                    userAgent(NETEASE_USER_AGENT)
                    header("Referer", NETEASE_REFERER)
                    requestTimeouts()
                    parameter("id", chosenId)
                    parameter("lv", -1)
                    parameter("kv", -1)
                    parameter("tv", -1)
                }
            } ?: return ProviderOutcome(null, responded = true)
        if (!lyricResponse.status.isSuccess()) {
            return ProviderOutcome(null, responded = true)
        }
        val lyricBody =
            runProvider("NetEase lyric body") { lyricResponse.body<JsonObject>() }
                ?: return ProviderOutcome(null, responded = true)
        val rawLyric =
            runCatching {
                lyricBody["lrc"]
                    ?.jsonObject
                    ?.get("lyric")
                    ?.jsonPrimitive
                    ?.contentOrNull
            }.getOrNull()
        return ProviderOutcome(rawLyric?.let { netEaseResultOf(it) }, responded = true)
    }

    private fun pickNetEaseSongId(
        songs: List<JsonElement>,
        metadata: DownloadTrackMetadata,
    ): Long? {
        if (songs.isEmpty()) {
            return null
        }

        fun JsonObject.songId(): Long? = this["id"]?.jsonPrimitive?.longOrNull

        fun JsonObject.durationMs(): Long? = this["dt"]?.jsonPrimitive?.longOrNull
        val objects = songs.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
        if (metadata.durationMs > 0) {
            val within =
                objects.mapNotNull { song ->
                    val id = song.songId() ?: return@mapNotNull null
                    val diff = abs((song.durationMs() ?: 0L) - metadata.durationMs)
                    if (diff <= MAX_DURATION_DIFF_MS) id to diff else null
                }
            within.minByOrNull { it.second }?.let { return it.first }
            return null
        }
        return objects.firstNotNullOfOrNull { it.songId() }
    }

    private fun netEaseResultOf(rawLyric: String): LyricsResult? {
        if (rawLyric.isBlank() || rawLyric.contains(NETEASE_NO_LYRICS_MARKER)) {
            return null
        }
        if (rawLyric.contains(NETEASE_INSTRUMENTAL_MARKER)) {
            return LyricsResult(INSTRUMENTAL_LRC, LyricsStatus.Instrumental)
        }
        val lyric = convertNetEaseYrc(rawLyric) ?: rawLyric
        if (lyric.isBlank()) {
            return null
        }
        return if (TIMESTAMP_REGEX.containsMatchIn(lyric)) {
            LyricsResult(lyric, LyricsStatus.Synced)
        } else {
            LyricsResult(lyric, LyricsStatus.Unsynced)
        }
    }

    /**
     * NetEase sometimes returns word-synced lyrics as JSON lines
     * (`{"t":ms,"c":[{"tx":"…"}]}`) in the `lrc` field; converts them to
     * plain `[mm:ss.xx]` LRC lines. Returns null when [raw] is not that shape.
     */
    private fun convertNetEaseYrc(raw: String): String? {
        val lines = raw.lines().filter { it.isNotBlank() }
        if (lines.isEmpty() || !lines.first().trimStart().startsWith("{")) {
            return null
        }
        val converted = mutableListOf<String>()
        for (line in lines) {
            val obj =
                runCatching {
                    Json
                        .parseToJsonElement(line)
                        .jsonObject
                }.getOrNull() ?: return null
            val timeMs = obj["t"]?.jsonPrimitive?.longOrNull ?: return null
            val segments =
                runCatching {
                    obj["c"]?.jsonArray?.mapNotNull { it.jsonObject["tx"]?.jsonPrimitive?.contentOrNull }.orEmpty()
                }.getOrElse { return null }
            if (segments.isEmpty()) {
                continue
            }
            converted += "[${formatLrcTimestamp(timeMs)}]${segments.joinToString("")}"
        }
        return converted.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun formatLrcTimestamp(timeMs: Long): String {
        val minutes = timeMs / 60_000
        val seconds = (timeMs % 60_000) / 1_000
        val centiseconds = (timeMs % 1_000) / 10
        return "%02d:%02d.%02d".format(minutes, seconds, centiseconds)
    }

    // -- Shared ----------------------------------------------------------------

    private data class ProviderOutcome(
        val result: LyricsResult?,
        val responded: Boolean,
    )

    private suspend inline fun <T> runProvider(
        label: String,
        block: suspend () -> T,
    ): T? =
        try {
            block()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            Log.w(TAG, "$label failed", throwable)
            null
        }

    private fun io.ktor.client.request.HttpRequestBuilder.requestTimeouts() {
        timeout {
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 10_000
            requestTimeoutMillis = 15_000
        }
    }

    private companion object {
        const val TAG = "DownloadLyrics"
        const val INSTRUMENTAL_LRC = "[au: instrumental]"
        const val LRCLIB_GET_URL = "https://lrclib.net/api/get"
        const val LRCLIB_SEARCH_URL = "https://lrclib.net/api/search"
        const val NETEASE_SEARCH_URL = "https://music.163.com/api/cloudsearch/pc"
        const val NETEASE_LYRIC_URL = "https://music.163.com/api/song/lyric/v1"
        const val NETEASE_REFERER = "https://music.163.com"
        const val NETEASE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
        const val NETEASE_NO_LYRICS_MARKER = "暂无歌词"
        const val NETEASE_INSTRUMENTAL_MARKER = "纯音乐"
        const val MAX_DURATION_DIFF_SECONDS = 2.0
        const val MAX_DURATION_DIFF_MS = 2_000L
        val TIMESTAMP_REGEX = Regex("""\[\d{1,3}:\d{2}(?:\.\d+)?]""")
    }
}
