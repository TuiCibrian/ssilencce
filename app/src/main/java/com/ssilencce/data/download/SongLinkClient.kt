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

package com.ssilencce.data.download

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Cross-links resolved through song.link (Odesli) for one catalog entity. */
@Serializable
internal data class SongLinkEntry(
    val spotifyId: String? = null,
    val spotifyUrl: String? = null,
    val youtubeMusicUrl: String? = null,
)

@Serializable
internal data class SongLinkResponseDto(
    val links: Map<String, SongLinkPlatformDto>? = null,
    val entitiesByUniqueId: Map<String, SongLinkEntityDto>? = null,
)

@Serializable
internal data class SongLinkPlatformDto(
    val url: String? = null,
    val id: String? = null,
)

@Serializable
internal data class SongLinkEntityDto(
    val title: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
)

@Serializable
internal data class SongLinkCacheFile(
    val entries: Map<String, SongLinkEntry> = emptyMap(),
    /** True once song.link confirmed its keyless API is permanently gone (run-12 wiring). */
    val serviceUnavailable: Boolean = false,
)

/**
 * Throttled song.link (api.song.link v1-alpha.1) client for cross-links.
 *
 * The public API allows ~10 requests/minute without a key, so every network
 * call is serialised behind a mutex with a minimum 6 s spacing between
 * requests. Successful cross-links are persisted to [cacheFile] keyed by
 * Deezer id (`track:<id>`, `album:<id>`, `playlist:<id>`), so repeats are
 * free. Any failure (network, non-2xx, malformed body) returns null and
 * never throws: callers leave the cross-link fields null.
 *
 * A confirmed permanent retirement (HTTP 401 `PUBLIC_API_ACCESS_DEPRECATED`
 * or HTTP 410, probed 2026-12-11) is persisted in the cache file: from then
 * on every lookup short-circuits to null immediately instead of paying the
 * 6 s throttle for a dead service on every track. Transient failures stay
 * retryable and are never recorded as permanent.
 */
internal class SongLinkClient(
    private val client: HttpClient,
    private val cacheFile: File,
) {
    private val mutex = Mutex()
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private var loaded = false
    private var cache: MutableMap<String, SongLinkEntry> = mutableMapOf()
    private var lastRequestAtMs = 0L
    private var serviceUnavailable = false

    /** Cache-only lookup; loads the persistent cache on first use. */
    suspend fun cached(key: String): SongLinkEntry? =
        mutex.withLock {
            loadLocked()
            cache[key]
        }

    /**
     * Cross-links for a Deezer track: cache first, network (by Deezer track
     * URL) only on a miss. Null when song.link cannot provide them.
     */
    suspend fun trackCrossLinks(
        deezerId: String,
        deezerUrl: String,
    ): SongLinkEntry? = crossLinks(key = "track:$deezerId", inputUrl = deezerUrl)

    /** Cross-links for a Deezer album/playlist collection URL. */
    suspend fun collectionCrossLinks(
        cacheKey: String,
        deezerUrl: String,
    ): SongLinkEntry? = crossLinks(key = cacheKey, inputUrl = deezerUrl)

    /**
     * Raw song.link lookup by any supported input URL (Spotify or Deezer).
     * Not cached by input URL; callers cache by the resolved Deezer id.
     * Used by `resolve()` where the Deezer entry may not be known yet.
     */
    suspend fun linksForInput(inputUrl: String): SongLinkResponseDto? =
        mutex.withLock {
            loadLocked()
            fetchLocked(inputUrl)
        }

    private suspend fun crossLinks(
        key: String,
        inputUrl: String,
    ): SongLinkEntry? =
        mutex.withLock {
            loadLocked()
            cache[key]?.let { return@withLock it }
            val response = fetchLocked(inputUrl) ?: return@withLock null
            val entry = response.toEntry()
            // Only persist when something was actually resolved; transient
            // failures must stay retryable on the next user action.
            if (entry.spotifyUrl != null || entry.youtubeMusicUrl != null) {
                cache[key] = entry
                persistLocked()
                entry
            } else {
                null
            }
        }

    /** True once song.link confirmed the keyless API is permanently retired. */
    suspend fun isServiceUnavailable(): Boolean =
        mutex.withLock {
            loadLocked()
            serviceUnavailable
        }

    /** Serialised, throttled GET; null on any failure. Caller holds [mutex]. */
    private suspend fun fetchLocked(inputUrl: String): SongLinkResponseDto? {
        // Confirmed permanent retirement: fail promptly, no throttle, no network.
        if (serviceUnavailable) return null
        val waitMs = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastRequestAtMs)
        if (lastRequestAtMs > 0 && waitMs > 0) delay(waitMs)
        lastRequestAtMs = System.currentTimeMillis()
        return try {
            val response =
                client.get(SONG_LINK_URL) {
                    parameter("url", inputUrl.encodeURLParameter())
                }
            val text = response.bodyAsText()
            val status = response.status.value
            if (status == HTTP_GONE || (status == HTTP_UNAUTHORIZED && text.contains(PERMANENT_CODE))) {
                serviceUnavailable = true
                persistLocked()
                null
            } else if (status !in 200..299) {
                null
            } else {
                json.decodeFromString(SongLinkResponseDto.serializer(), text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun SongLinkResponseDto.toEntry(): SongLinkEntry =
        SongLinkEntry(
            spotifyId = links?.get("spotify")?.id,
            spotifyUrl = links?.get("spotify")?.url,
            youtubeMusicUrl = links?.get("youtubeMusic")?.url,
        )

    /** Loads the persistent cache once. Caller holds [mutex]. */
    private suspend fun loadLocked() {
        if (loaded) return
        loaded = true
        cache =
            withContext(Dispatchers.IO) {
                try {
                    if (cacheFile.isFile) {
                        val stored = json.decodeFromString(SongLinkCacheFile.serializer(), cacheFile.readText())
                        serviceUnavailable = stored.serviceUnavailable
                        stored.entries.toMutableMap()
                    } else {
                        mutableMapOf()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutableMapOf()
                }
            }
    }

    /** Writes the cache (tmp file + rename). Caller holds [mutex]. */
    private suspend fun persistLocked() {
        val snapshot = cache.toMap()
        withContext(Dispatchers.IO) {
            try {
                val parent = cacheFile.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()
                val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
                tmp.writeText(
                    json.encodeToString(
                        SongLinkCacheFile.serializer(),
                        SongLinkCacheFile(snapshot, serviceUnavailable),
                    ),
                )
                if (!tmp.renameTo(cacheFile)) {
                    cacheFile.writeText(tmp.readText())
                    tmp.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Best-effort persistence; the in-memory cache still applies.
            }
        }
    }

    private companion object {
        const val SONG_LINK_URL = "https://api.song.link/v1-alpha.1/links"

        /** 10 requests/minute sustained => at least 6 s between calls. */
        const val MIN_INTERVAL_MS = 6_000L

        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_GONE = 410

        /** Odesli's keyless-retirement error code (probed live 2026-12-11). */
        const val PERMANENT_CODE = "PUBLIC_API_ACCESS_DEPRECATED"
    }
}
