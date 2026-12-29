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

import com.ssilencce.core.model.download.DownloadCollectionKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/** One track reference extracted from a Spotify embed page. */
internal data class EmbedTrackRef(
    val spotifyId: String?,
    val spotifyUrl: String?,
    val title: String,
    val artists: List<String>,
    val durationMs: Long = 0L,
    val isrc: String? = null,
)

/** A Spotify embed page reduced to what catalog resolution needs. */
internal data class ParsedEmbed(
    val kind: DownloadCollectionKind,
    val id: String,
    val name: String,
    val subtitle: String?,
    val coverUrl: String?,
    val tracks: List<EmbedTrackRef>,
    /**
     * True when the rendered track list reached the SSR cap observed live
     * (run-12 wiring): the public embed page renders only the first tracks
     * and exposes no total, so a capped list must never be presented as a
     * complete collection.
     */
    val possiblyTruncated: Boolean = false,
)

/**
 * Parser for the public Spotify embed pages
 * (`https://open.spotify.com/embed/<kind>/<id>`). Keyless, but fragile:
 * the server-rendered `__NEXT_DATA__` JSON shape is unofficial, so every
 * structural surprise surfaces as a clear [MusicCatalogException] instead
 * of a crash. Album and playlist entities share the same `trackList`
 * shape (album verified live 2026-12-10 with a valid 11-track album:
 * same entity keys, `type = album`, no `coverArt`, visualIdentity cover);
 * track entities carry `artists` directly. Embed playlist/album
 * data currently exposes no ISRC (probed 2026-12-11); when present the
 * parser still reads it so resolution can prefer the ISRC search.
 */
internal object SpotifyEmbedParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(
        html: String,
        kind: DownloadCollectionKind,
        expectedId: String,
    ): ParsedEmbed {
        val root = extractNextData(html, kind)
        val pageProps = root.obj("props")?.obj("pageProps")
        val status = pageProps?.primitive("status")?.contentOrNull?.toIntOrNull()
        if (status == 404) {
            throw MusicCatalogException("Spotify ${kind.name.lowercase()} not found (private, removed or invalid link).")
        }
        val entity =
            pageProps
                ?.obj("state")
                ?.obj("data")
                ?.obj("entity")
                ?: throw formatChanged(kind)

        val name =
            entity.str("name") ?: entity.str("title")
                ?: throw formatChanged(kind)
        val coverUrl = coverOf(entity)
        return when (kind) {
            DownloadCollectionKind.Track -> {
                val artists = entity.artistsArray()
                ParsedEmbed(
                    kind = kind,
                    id = expectedId,
                    name = name,
                    subtitle = artists.firstOrNull(),
                    coverUrl = coverUrl,
                    tracks =
                        listOf(
                            EmbedTrackRef(
                                spotifyId = expectedId,
                                spotifyUrl = entity.str("uri")?.let(::uriToUrl) ?: spotifyUrl(kind, expectedId),
                                title = name,
                                artists = artists,
                                durationMs = entity.primitive("duration")?.longOrNull ?: 0L,
                                isrc = entity.str("isrc"),
                            ),
                        ),
                )
            }

            DownloadCollectionKind.Album,
            DownloadCollectionKind.Playlist,
            -> {
                val trackList =
                    entity["trackList"]?.let { runCatching { it.jsonArray }.getOrNull() }
                        ?: throw formatChanged(kind)
                val subtitle =
                    entity.str("subtitle")
                        ?: entity.nameList("authors").joinToString(", ").ifBlank { null }
                        ?: entity.nameList("artists").joinToString(", ").ifBlank { null }
                ParsedEmbed(
                    kind = kind,
                    id = expectedId,
                    name = name,
                    subtitle = subtitle,
                    coverUrl = coverUrl,
                    tracks = trackList.mapNotNull { item -> item.jsonObject.toTrackRef() },
                    possiblyTruncated = trackList.size >= EMBED_TRACK_CAP,
                )
            }
        }
    }

    private fun extractNextData(
        html: String,
        kind: DownloadCollectionKind,
    ): JsonObject {
        val marker = "<script id=\"__NEXT_DATA__\""
        val start = html.indexOf(marker)
        if (start < 0) throw formatChanged(kind)
        val jsonStart = html.indexOf('>', start).takeIf { it >= 0 }?.plus(1) ?: throw formatChanged(kind)
        val jsonEnd = html.indexOf("</script>", jsonStart)
        if (jsonEnd < 0) throw formatChanged(kind)
        val text = html.substring(jsonStart, jsonEnd).trim()
        return try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            throw formatChanged(kind)
        }
    }

    private fun formatChanged(kind: DownloadCollectionKind): MusicCatalogException =
        MusicCatalogException(
            "Could not read the Spotify ${kind.name.lowercase()} page. Its format may have changed; " +
                "try again later or paste a Deezer link instead.",
        )

    private fun JsonObject.toTrackRef(): EmbedTrackRef? {
        val title = str("title") ?: str("name") ?: return null
        val uri = str("uri")
        val spotifyId = uri?.substringAfterLast(':')?.takeIf { it.isNotBlank() }
        val artists =
            artistsArray().ifEmpty {
                str("subtitle")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
            }
        return EmbedTrackRef(
            spotifyId = spotifyId,
            spotifyUrl = uri?.let(::uriToUrl) ?: spotifyId?.let { spotifyUrl(DownloadCollectionKind.Track, it) },
            title = title,
            artists = artists,
            durationMs = primitive("duration")?.longOrNull ?: 0L,
            isrc = str("isrc"),
        )
    }

    private fun JsonObject.artistsArray(): List<String> {
        val array = this["artists"] ?: return emptyList()
        val elements = runCatching { array.jsonArray }.getOrNull() ?: return emptyList()
        return elements.mapNotNull { element ->
            runCatching { element.jsonObject.str("name") }.getOrNull()
        }
    }

    private fun JsonObject.nameList(key: String): List<String> {
        val array = this[key] ?: return emptyList()
        val elements = runCatching { array.jsonArray }.getOrNull() ?: return emptyList()
        return elements.mapNotNull { element ->
            runCatching { element.jsonObject.str("name") }.getOrNull()
        }
    }

    /** Largest cover available from coverArt sources or visualIdentity images. */
    private fun coverOf(entity: JsonObject): String? {
        val sources =
            runCatching { entity.obj("coverArt")?.get("sources")?.jsonArray }.getOrNull()
                ?: runCatching { entity.obj("visualIdentity")?.get("image")?.jsonArray }.getOrNull()
                ?: return null
        var bestUrl: String? = null
        var bestArea = -1L
        for (element in sources) {
            val item = runCatching { element.jsonObject }.getOrNull() ?: continue
            val url = item.str("url") ?: continue
            val width = item.primitive("width")?.longOrNull ?: item.primitive("maxWidth")?.longOrNull ?: 0L
            val height = item.primitive("height")?.longOrNull ?: item.primitive("maxHeight")?.longOrNull ?: 0L
            val area = width * height
            if (area > bestArea) {
                bestArea = area
                bestUrl = url
            }
        }
        return bestUrl ?: sources.firstOrNull()?.let { runCatching { it.jsonObject.str("url") }.getOrNull() }
    }

    private fun uriToUrl(uri: String): String = "https://open.spotify.com/" + uri.removePrefix("spotify:").replace(':', '/')

    private fun spotifyUrl(
        kind: DownloadCollectionKind,
        id: String,
    ): String = "https://open.spotify.com/${kind.name.lowercase()}/$id"

    private fun JsonObject.obj(key: String): JsonObject? = runCatching { this[key]?.jsonObject }.getOrNull()

    private fun JsonObject.str(key: String): String? = runCatching { (this[key] as? JsonPrimitive)?.contentOrNull }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun JsonObject.primitive(key: String): JsonPrimitive? = this[key] as? JsonPrimitive

    /**
     * Server-rendered embed track cap probed live 2026-12-10: a public
     * 200-track playlist rendered exactly 100 tracks (genuine 50-track
     * playlists rendered all 50). The payload carries no total, so any list
     * at the cap is treated as possibly truncated (fail-safe).
     */
    const val EMBED_TRACK_CAP = 100
}
