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

import android.content.Context
import com.ssilencce.core.model.download.DownloadCollection
import com.ssilencce.core.model.download.DownloadCollectionKind
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.SpotifyAlbumSummary
import com.ssilencce.core.model.download.SpotifyPlaylistSummary
import com.ssilencce.core.model.download.SpotifySearchPage
import com.ssilencce.extensions.utilities.normalize
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URI
import kotlin.math.abs

/**
 * Recoverable catalog failure (network, Deezer error, unreadable Spotify
 * embed page, not found). Messages are English diagnostics; the UI layer
 * maps them to localized strings.
 */
class MusicCatalogException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * [MusicCatalog] backed by the public Deezer API (api.deezer.com, no key)
 * plus song.link cross-links (see [SongLinkClient]). No Spotify Web API and
 * no credential exists anywhere in this implementation.
 *
 * Mapping follows the user pipeline guide §1 with Deezer fields: year from
 * `release_date`, cover `cover_xl`, label and album genres from the album
 * detail, disc total
 * = max `disk_number` across the album tracks, album artist =
 * `album.artist.name`, track artists = contributors (Main first). List
 * endpoints omit some fields (search tracks have no contributors/positions/
 * label; playlist tracks have no positions), so `album()`/`playlist()` and
 * every `resolve()` flow enrich best-effort (track detail for contributors,
 * album detail for label/totals) without ever failing the whole call.
 * Interactive `search*()` calls return browse-level metadata and only fill
 * cross-links from the persistent song.link cache; network cross-link
 * lookups happen in `resolve()`.
 *
 * Spotify links: track/album go through song.link to a Deezer entry
 * (fallback: title/artist Deezer search, using embed-page data when
 * song.link is unavailable); playlists go through the public embed page
 * parser, then each track is matched on Deezer by ISRC when available or
 * by artist+title search. Spotify embed pages expose no ISRC today, so the
 * artist+title path is the operative one there.
 */
class DeezerMusicCatalog(
    private val client: HttpClient,
    context: Context,
) : MusicCatalog {
    private val songLink =
        SongLinkClient(
            client = client,
            cacheFile = File(context.applicationContext.filesDir, "downloads/songlink_cache.json"),
        )
    private val json = Json { ignoreUnknownKeys = true }

    // region search

    override suspend fun searchTracks(
        query: String,
        offset: Int,
    ): SpotifySearchPage<DownloadTrackMetadata> {
        if (query.isBlank()) return SpotifySearchPage(emptyList(), offset, 0)
        val safeOffset = offset.coerceAtLeast(0)
        val page = deezerSearchTracks(query, safeOffset, SEARCH_PAGE_SIZE)
        val items = mutableListOf<DownloadTrackMetadata>()
        for (dto in page.data) {
            items += withCachedCrossLinks(metaFromListTrack(dto))
        }
        return SpotifySearchPage(items, safeOffset, page.total)
    }

    override suspend fun searchAlbums(
        query: String,
        offset: Int,
    ): SpotifySearchPage<SpotifyAlbumSummary> {
        if (query.isBlank()) return SpotifySearchPage(emptyList(), offset, 0)
        val safeOffset = offset.coerceAtLeast(0)
        val page = deezerSearchAlbums(query, safeOffset, SEARCH_PAGE_SIZE)
        val items = mutableListOf<SpotifyAlbumSummary>()
        for (dto in page.data) {
            val cached = songLink.cached("album:${dto.id}")
            items +=
                SpotifyAlbumSummary(
                    id = dto.id.toString(),
                    name = dto.title,
                    artists = listOfNotNull(dto.artist?.name?.takeIf { it.isNotBlank() }),
                    coverUrl = dto.coverXl,
                    spotifyUrl = cached?.spotifyUrl,
                    totalTracks = dto.nbTracks?.takeIf { it > 0 },
                    releaseYear = null,
                )
        }
        return SpotifySearchPage(items, safeOffset, page.total)
    }

    override suspend fun searchPlaylists(
        query: String,
        offset: Int,
    ): SpotifySearchPage<SpotifyPlaylistSummary> {
        if (query.isBlank()) return SpotifySearchPage(emptyList(), offset, 0)
        val safeOffset = offset.coerceAtLeast(0)
        val page = deezerSearchPlaylists(query, safeOffset, SEARCH_PAGE_SIZE)
        val items = mutableListOf<SpotifyPlaylistSummary>()
        for (dto in page.data) {
            val cached = songLink.cached("playlist:${dto.id}")
            items +=
                SpotifyPlaylistSummary(
                    id = dto.id.toString(),
                    name = dto.title,
                    owner = dto.user?.name,
                    coverUrl = dto.pictureXl,
                    spotifyUrl = cached?.spotifyUrl,
                    trackCount = dto.nbTracks?.takeIf { it > 0 },
                )
        }
        return SpotifySearchPage(items, safeOffset, page.total)
    }

    // endregion

    // region album / playlist

    override suspend fun album(id: String): DownloadCollection {
        val albumId = parseDeezerId(id, "album")
        val detail = deezerAlbumDetail(albumId)
        val trackDtos = pagedTracks("/album/$albumId/tracks")
        val discTotal = trackDtos.mapNotNull { it.diskNumber }.maxOrNull()
        val trackTotal = detail.nbTracks?.takeIf { it > 0 } ?: trackDtos.size.takeIf { it > 0 }
        val year = detail.releaseDate.yearOrNull()
        var tracks =
            trackDtos.map { dto ->
                metaFromListTrack(
                    dto = dto,
                    albumArtist = detail.artist?.name,
                    album = detail.title,
                    trackTotal = trackTotal,
                    discTotal = discTotal,
                    year = year,
                    coverUrl = detail.coverXl ?: dto.album?.coverXl,
                    label = detail.label,
                    genres = detail.genreNames(),
                )
            }
        tracks = enrichContributors(tracks)
        tracks = tracks.map { withCachedCrossLinks(it) }
        val cached = songLink.cached("album:$albumId")
        return DownloadCollection(
            kind = DownloadCollectionKind.Album,
            id = albumId.toString(),
            name = detail.title,
            subtitle = detail.artist?.name,
            coverUrl = detail.coverXl,
            spotifyUrl = cached?.spotifyUrl,
            tracks = tracks,
        )
    }

    override suspend fun playlist(id: String): DownloadCollection {
        val playlistId = parseDeezerId(id, "playlist")
        val detail = deezerPlaylistDetail(playlistId)
        val trackDtos = pagedTracks("/playlist/$playlistId/tracks")
        val albumCache = mutableMapOf<Long, DeezerAlbumDetailDto?>()
        val discTotalCache = mutableMapOf<Long, Int?>()
        val tracks = mutableListOf<DownloadTrackMetadata>()
        for (dto in trackDtos) {
            val albumId = dto.album?.id?.takeIf { it > 0 }
            val albumDetail = albumId?.let { albumDetailCached(it, albumCache) }
            var meta =
                metaFromListTrack(
                    dto = dto,
                    albumArtist = albumDetail?.artist?.name,
                    trackTotal = albumDetail?.nbTracks?.takeIf { it > 0 },
                    // Authoritative disc total (run-12 wiring): max disk_number
                    // across the track's own album, fetched once per album.
                    discTotal = albumId?.let { albumDiscTotalCached(it, discTotalCache) },
                    year = albumDetail?.releaseDate.yearOrNull(),
                    coverUrl = dto.album?.coverXl ?: albumDetail?.coverXl,
                    label = albumDetail?.label,
                    genres = albumDetail?.genreNames().orEmpty(),
                )
            meta = enrichContributors(listOf(meta)).first()
            tracks += withCachedCrossLinks(meta)
        }
        val cached = songLink.cached("playlist:$playlistId")
        return DownloadCollection(
            kind = DownloadCollectionKind.Playlist,
            id = playlistId.toString(),
            name = detail.title,
            subtitle = detail.creator?.name,
            coverUrl = detail.pictureXl,
            spotifyUrl = cached?.spotifyUrl,
            tracks = tracks,
        )
    }

    // endregion

    // region resolve

    override suspend fun resolve(url: String): DownloadCollection =
        when (val ref = parseLinkRef(url)) {
            is LinkRef.Deezer -> resolveDeezer(ref)
            is LinkRef.Spotify -> resolveSpotify(ref)
        }

    private suspend fun resolveDeezer(ref: LinkRef.Deezer): DownloadCollection =
        when (ref.kind) {
            DownloadCollectionKind.Track -> {
                var meta = fullMetadataForTrackId(ref.id)
                meta = withNetworkCrossLinks(meta)
                DownloadCollection(
                    kind = DownloadCollectionKind.Track,
                    id = ref.id.toString(),
                    name = meta.title,
                    subtitle = meta.artists.joinToString(", ").ifBlank { null },
                    coverUrl = meta.coverUrl,
                    spotifyUrl = meta.spotifyUrl,
                    tracks = listOf(meta),
                )
            }

            DownloadCollectionKind.Album -> {
                val collection = album(ref.id.toString())
                val entry =
                    songLink.collectionCrossLinks(
                        cacheKey = "album:${ref.id}",
                        deezerUrl = "https://www.deezer.com/album/${ref.id}",
                    )
                collection.copy(spotifyUrl = entry?.spotifyUrl ?: collection.spotifyUrl)
            }

            DownloadCollectionKind.Playlist -> {
                val collection = playlist(ref.id.toString())
                val entry =
                    songLink.collectionCrossLinks(
                        cacheKey = "playlist:${ref.id}",
                        deezerUrl = "https://www.deezer.com/playlist/${ref.id}",
                    )
                collection.copy(spotifyUrl = entry?.spotifyUrl ?: collection.spotifyUrl)
            }
        }

    private suspend fun resolveSpotify(ref: LinkRef.Spotify): DownloadCollection =
        when (ref.kind) {
            DownloadCollectionKind.Track -> resolveSpotifyTrack(ref.id)
            DownloadCollectionKind.Album -> resolveSpotifyAlbum(ref.id)
            DownloadCollectionKind.Playlist -> resolveSpotifyPlaylist(ref.id)
        }

    private suspend fun resolveSpotifyTrack(spotifyId: String): DownloadCollection {
        val canonical = "https://open.spotify.com/track/$spotifyId"
        val songLinkResponse = songLink.linksForInput(canonical)
        val deezerId =
            songLinkResponse
                ?.links
                ?.get("deezer")
                ?.url
                ?.let(::deezerRefFromUrl)
                ?.id
        if (deezerId != null) {
            val meta =
                fullMetadataForTrackId(deezerId).copy(
                    spotifyId = spotifyId,
                    spotifyUrl = canonical,
                    youtubeMusicUrl = songLinkResponse.links["youtubeMusic"]?.url,
                )
            return trackCollection(meta)
        }
        // Fallback: embed page gives title/artists/duration without any key.
        val embed = SpotifyEmbedParser.parse(fetchEmbed(DownloadCollectionKind.Track, spotifyId), DownloadCollectionKind.Track, spotifyId)
        val ref =
            embed.tracks.firstOrNull()
                ?: throw MusicCatalogException("Could not read this Spotify track link.")
        val meta = embedTrackToMeta(ref) ?: embedOnlyMeta(ref)
        return trackCollection(meta.copy(spotifyUrl = canonical))
    }

    private suspend fun resolveSpotifyAlbum(spotifyId: String): DownloadCollection {
        val canonical = "https://open.spotify.com/album/$spotifyId"
        val songLinkResponse = songLink.linksForInput(canonical)
        val deezerId =
            songLinkResponse
                ?.links
                ?.get("deezer")
                ?.url
                ?.let(::deezerRefFromUrl)
                ?.id
        if (deezerId != null) {
            return album(deezerId.toString()).copy(spotifyUrl = canonical)
        }
        val embed = SpotifyEmbedParser.parse(fetchEmbed(DownloadCollectionKind.Album, spotifyId), DownloadCollectionKind.Album, spotifyId)
        val query = embedArtistQuery(embed) + " " + embed.name
        val deezerAlbumId =
            bestEffort { deezerSearchAlbums(query.trim(), 0, 5).data }
                ?.let { page ->
                    page.firstOrNull { it.title.normalize().equals(embed.name.normalize(), ignoreCase = true) }
                        ?: page.firstOrNull()
                }?.id
        if (deezerAlbumId != null) {
            val collection = album(deezerAlbumId.toString())
            val tracks =
                collection.tracks.map { track ->
                    val ref = embed.tracks.firstOrNull { it.title.normalize().equals(track.title.normalize(), ignoreCase = true) }
                    if (ref != null) {
                        track.copy(spotifyId = ref.spotifyId, spotifyUrl = ref.spotifyUrl)
                    } else {
                        track
                    }
                }
            return collection.copy(spotifyUrl = canonical, tracks = tracks)
        }
        if (embed.possiblyTruncated) {
            // Same embed cap as playlists: never present a partial album as complete.
            throw MusicCatalogException(
                "This Spotify album is longer than the public page exposes " +
                    "(only the first ${SpotifyEmbedParser.EMBED_TRACK_CAP} tracks are readable) " +
                    "and no complete Deezer album matched. Paste a Deezer album link instead.",
            )
        }
        // No Deezer album matched: keep the embed tracks (Spotify identity only).
        return DownloadCollection(
            kind = DownloadCollectionKind.Album,
            id = spotifyId,
            name = embed.name,
            subtitle = embed.subtitle,
            coverUrl = embed.coverUrl,
            spotifyUrl = canonical,
            tracks = embed.tracks.map { embedOnlyMeta(it, album = embed.name) },
        )
    }

    private suspend fun resolveSpotifyPlaylist(spotifyId: String): DownloadCollection {
        val canonical = "https://open.spotify.com/playlist/$spotifyId"
        val embed =
            SpotifyEmbedParser.parse(
                fetchEmbed(DownloadCollectionKind.Playlist, spotifyId),
                DownloadCollectionKind.Playlist,
                spotifyId,
            )
        if (embed.tracks.isEmpty()) {
            throw MusicCatalogException(
                "This Spotify playlist has no readable tracks (empty, private or format changed).",
            )
        }
        if (embed.possiblyTruncated) {
            // The public embed page renders only the first tracks of a long
            // playlist (probed cap 100) and exposes no total: importing it
            // would silently drop the rest, so fail with the limitation.
            throw MusicCatalogException(
                "This Spotify playlist is longer than the public page exposes " +
                    "(only the first ${SpotifyEmbedParser.EMBED_TRACK_CAP} tracks are readable). " +
                    "Paste a Deezer playlist link instead.",
            )
        }
        val tracks = mutableListOf<DownloadTrackMetadata>()
        for (ref in embed.tracks) {
            tracks += embedTrackToMeta(ref) ?: embedOnlyMeta(ref)
        }
        return DownloadCollection(
            kind = DownloadCollectionKind.Playlist,
            id = spotifyId,
            name = embed.name,
            subtitle = embed.subtitle,
            coverUrl = embed.coverUrl,
            spotifyUrl = canonical,
            tracks = tracks,
        )
    }

    /**
     * Best-effort full Deezer metadata for one embed track: ISRC search when
     * the embed provided an ISRC, otherwise artist+title search, then track
     * detail + album detail enrichment. Null when no Deezer match exists.
     */
    private suspend fun embedTrackToMeta(ref: EmbedTrackRef): DownloadTrackMetadata? {
        val candidate = bestDeezerTrack(ref) ?: return null
        var meta =
            bestEffort { fullMetadataForTrackId(candidate.id) }
                ?: metaFromListTrack(candidate)
        meta =
            meta.copy(
                spotifyId = ref.spotifyId ?: meta.spotifyId,
                spotifyUrl = ref.spotifyUrl ?: meta.spotifyUrl,
            )
        return withCachedCrossLinks(meta)
    }

    private fun embedOnlyMeta(
        ref: EmbedTrackRef,
        album: String? = null,
    ): DownloadTrackMetadata =
        DownloadTrackMetadata(
            spotifyId = ref.spotifyId,
            title = ref.title,
            artists = ref.artists,
            album = album,
            spotifyUrl = ref.spotifyUrl,
            isrc = ref.isrc,
            durationMs = ref.durationMs,
        )

    private fun trackCollection(meta: DownloadTrackMetadata): DownloadCollection =
        DownloadCollection(
            kind = DownloadCollectionKind.Track,
            id = meta.deezerId ?: meta.spotifyId ?: meta.title,
            name = meta.title,
            subtitle = meta.artists.joinToString(", ").ifBlank { null },
            coverUrl = meta.coverUrl,
            spotifyUrl = meta.spotifyUrl,
            tracks = listOf(meta),
        )

    private fun embedArtistQuery(embed: ParsedEmbed): String = embed.subtitle?.trim().orEmpty()

    // endregion

    // region metadata assembly + enrichment

    /** Browse-level metadata from a list/search track DTO (no extra fetches). */
    private fun metaFromListTrack(
        dto: DeezerTrackDto,
        albumArtist: String? = null,
        album: String? = dto.album?.title,
        trackTotal: Int? = null,
        discTotal: Int? = null,
        year: Int? = dto.releaseDate.yearOrNull(),
        coverUrl: String? = dto.album?.coverXl,
        label: String? = null,
        genres: List<String> = emptyList(),
        composer: String? = dto.contributorsComposerNames(),
    ): DownloadTrackMetadata =
        DownloadTrackMetadata(
            deezerId = dto.id.toString(),
            title = dto.title,
            artists = dto.artistNames(),
            albumArtist = albumArtist,
            composer = composer,
            album = album,
            trackNumber = dto.trackPosition,
            trackTotal = trackTotal,
            discNumber = dto.diskNumber,
            discTotal = discTotal,
            year = year,
            // Catalog genres preset the editable genre field ("; "-joined);
            // the tag writer re-joins [genres] with the configured separator
            // unless the user edited the genre in the review step.
            genre = genres.joinToString("; ").ifBlank { null },
            genres = genres,
            coverUrl = coverUrl,
            label = label,
            deezerUrl = dto.link ?: "https://www.deezer.com/track/${dto.id}",
            isrc = dto.isrc,
            durationMs = dto.duration.toLong() * 1000L,
        )

    /** Full metadata for one Deezer track id (detail + album detail). */
    private suspend fun fullMetadataForTrackId(deezerTrackId: Long): DownloadTrackMetadata {
        val dto = deezerTrackDetail(deezerTrackId)
        val albumDetail =
            dto.album
                ?.id
                ?.takeIf { it > 0 }
                ?.let { bestEffort { deezerAlbumDetail(it) } }
        // No guessed fallback (run-12 wiring): without the album's own track
        // list the disc total is unknown (null), never the disc number itself.
        val discTotal =
            albumDetail?.let { detail ->
                bestEffort { pagedTracks("/album/${detail.id}/tracks").mapNotNull { it.diskNumber }.maxOrNull() }
            }
        return metaFromListTrack(
            dto = dto,
            albumArtist = albumDetail?.artist?.name ?: dto.artist?.name,
            album = albumDetail?.title ?: dto.album?.title,
            trackTotal = albumDetail?.nbTracks?.takeIf { it > 0 },
            discTotal = discTotal,
            year = dto.releaseDate.yearOrNull() ?: albumDetail?.releaseDate.yearOrNull(),
            coverUrl = dto.album?.coverXl ?: albumDetail?.coverXl,
            label = albumDetail?.label,
            genres = albumDetail?.genreNames().orEmpty(),
        )
    }

    /** Fills contributors/track positions from `/track/{id}` where list DTOs lack them. */
    private suspend fun enrichContributors(tracks: List<DownloadTrackMetadata>): List<DownloadTrackMetadata> {
        if (tracks.isEmpty()) return tracks
        val out = mutableListOf<DownloadTrackMetadata>()
        for (meta in tracks) {
            val deezerId = meta.deezerId?.toLongOrNull()
            val dto = deezerId?.let { bestEffort { deezerTrackDetail(it) } }
            if (dto == null) {
                out += meta
                continue
            }
            out +=
                meta.copy(
                    artists = dto.contributorsNames() ?: meta.artists,
                    composer = meta.composer ?: dto.contributorsComposerNames(),
                    trackNumber = meta.trackNumber ?: dto.trackPosition,
                    discNumber = meta.discNumber ?: dto.diskNumber,
                    year = meta.year ?: dto.releaseDate.yearOrNull(),
                    isrc = meta.isrc ?: dto.isrc,
                    album = meta.album ?: dto.album?.title,
                    coverUrl = meta.coverUrl ?: dto.album?.coverXl,
                )
        }
        return out
    }

    private suspend fun withCachedCrossLinks(meta: DownloadTrackMetadata): DownloadTrackMetadata {
        val deezerId = meta.deezerId ?: return meta
        val entry = songLink.cached("track:$deezerId") ?: return meta
        return meta.copy(
            spotifyId = meta.spotifyId ?: entry.spotifyId,
            spotifyUrl = meta.spotifyUrl ?: entry.spotifyUrl,
            youtubeMusicUrl = meta.youtubeMusicUrl ?: entry.youtubeMusicUrl,
        )
    }

    private suspend fun withNetworkCrossLinks(meta: DownloadTrackMetadata): DownloadTrackMetadata {
        val deezerId = meta.deezerId ?: return meta
        val entry =
            songLink.trackCrossLinks(
                deezerId = deezerId,
                deezerUrl = meta.deezerUrl ?: "https://www.deezer.com/track/$deezerId",
            ) ?: return meta
        return meta.copy(
            spotifyId = meta.spotifyId ?: entry.spotifyId,
            spotifyUrl = meta.spotifyUrl ?: entry.spotifyUrl,
            youtubeMusicUrl = meta.youtubeMusicUrl ?: entry.youtubeMusicUrl,
        )
    }

    private suspend fun albumDetailCached(
        albumId: Long,
        cache: MutableMap<Long, DeezerAlbumDetailDto?>,
    ): DeezerAlbumDetailDto? {
        if (cache.containsKey(albumId)) return cache[albumId]
        val detail = bestEffort { deezerAlbumDetail(albumId) }
        cache[albumId] = detail
        return detail
    }

    /** Max `disk_number` across one album's tracks (guide §1 disc total), once per album. */
    private suspend fun albumDiscTotalCached(
        albumId: Long,
        cache: MutableMap<Long, Int?>,
    ): Int? {
        if (cache.containsKey(albumId)) return cache[albumId]
        val total =
            bestEffort {
                pagedTracks("/album/$albumId/tracks").mapNotNull { it.diskNumber }.maxOrNull()
            }
        cache[albumId] = total
        return total
    }

    /** Artist+title (or ISRC) Deezer search with duration/title best match. */
    private suspend fun bestDeezerTrack(ref: EmbedTrackRef): DeezerTrackDto? {
        val byIsrc =
            ref.isrc?.let { isrc ->
                bestEffort { deezerSearchTracks("isrc:$isrc", 0, 5).data }?.takeIf { it.isNotEmpty() }
            }
        val candidates =
            byIsrc
                ?: run {
                    val query = (ref.artists.joinToString(" ") + " " + ref.title).trim()
                    if (query.isBlank()) {
                        null
                    } else {
                        bestEffort { deezerSearchTracks(query, 0, BEST_MATCH_LIMIT).data }
                    }
                }
                ?: return null
        if (candidates.isEmpty()) return null
        val wantedTitle = ref.title.normalize().lowercase()
        val wantedArtists = ref.artists.map { it.normalize().lowercase() }

        fun titleMiss(dto: DeezerTrackDto): Int = if (dto.title.normalize().lowercase() == wantedTitle) 0 else 1

        fun artistMiss(dto: DeezerTrackDto): Int {
            if (wantedArtists.isEmpty()) return 0
            val names = dto.artistNames().map { it.normalize().lowercase() }
            val hit =
                names.any { candidate ->
                    wantedArtists.any { wanted ->
                        wanted == candidate || wanted.contains(candidate) || candidate.contains(wanted)
                    }
                }
            return if (hit) 0 else 1
        }

        fun durationDiffMs(dto: DeezerTrackDto): Long = if (ref.durationMs <= 0L) 0L else abs(dto.duration.toLong() * 1000L - ref.durationMs)
        return candidates.minWithOrNull(
            compareBy<DeezerTrackDto> { titleMiss(it) }
                .thenBy { artistMiss(it) }
                .thenBy { durationDiffMs(it) },
        )
    }

    // endregion

    // region Deezer transport

    private suspend fun deezerSearchTracks(
        query: String,
        offset: Int,
        limit: Int,
    ): DeezerPageDto<DeezerTrackDto> =
        deezerPage(
            path = "/search/track",
            params = listOf("q" to query, "limit" to limit.toString(), "index" to offset.toString()),
            serializer = DeezerPageDto.serializer(DeezerTrackDto.serializer()),
        )

    private suspend fun deezerSearchAlbums(
        query: String,
        offset: Int,
        limit: Int,
    ): DeezerPageDto<DeezerAlbumSummaryDto> =
        deezerPage(
            path = "/search/album",
            params = listOf("q" to query, "limit" to limit.toString(), "index" to offset.toString()),
            serializer = DeezerPageDto.serializer(DeezerAlbumSummaryDto.serializer()),
        )

    private suspend fun deezerSearchPlaylists(
        query: String,
        offset: Int,
        limit: Int,
    ): DeezerPageDto<DeezerPlaylistSummaryDto> =
        deezerPage(
            path = "/search/playlist",
            params = listOf("q" to query, "limit" to limit.toString(), "index" to offset.toString()),
            serializer = DeezerPageDto.serializer(DeezerPlaylistSummaryDto.serializer()),
        )

    /** All tracks of an album/playlist list endpoint, paging until `total` is covered. */
    private suspend fun pagedTracks(path: String): List<DeezerTrackDto> {
        val out = mutableListOf<DeezerTrackDto>()
        var index = 0
        while (true) {
            val page =
                deezerPage(
                    path = path,
                    params = listOf("limit" to TRACKS_PAGE_SIZE.toString(), "index" to index.toString()),
                    serializer = DeezerPageDto.serializer(DeezerTrackDto.serializer()),
                )
            if (page.data.isEmpty()) break
            out += page.data
            index += page.data.size
            if (out.size >= page.total || page.data.size < TRACKS_PAGE_SIZE) break
            if (out.size >= MAX_TRACKS) break
        }
        return out
    }

    private suspend fun deezerTrackDetail(id: Long): DeezerTrackDto = decode(deezerGetText("/track/$id", emptyList()), DeezerTrackDto.serializer())

    private suspend fun deezerAlbumDetail(id: Long): DeezerAlbumDetailDto = decode(deezerGetText("/album/$id", emptyList(), noCache = true), DeezerAlbumDetailDto.serializer())

    private suspend fun deezerPlaylistDetail(id: Long): DeezerPlaylistDetailDto = decode(deezerGetText("/playlist/$id", emptyList()), DeezerPlaylistDetailDto.serializer())

    private suspend fun <T> deezerPage(
        path: String,
        params: List<Pair<String, String>>,
        serializer: KSerializer<DeezerPageDto<T>>,
    ): DeezerPageDto<T> = decode(deezerGetText(path, params), serializer)

    /**
     * GET against api.deezer.com returning the body text. Deezer reports
     * errors inside a 200 JSON body (`error.code`); code 4 (quota) retries
     * once after 5 s. Network/HTTP failures become [MusicCatalogException].
     */
    private suspend fun deezerGetText(
        path: String,
        params: List<Pair<String, String>>,
        noCache: Boolean = false,
    ): String {
        var retriedQuota = false
        while (true) {
            val response: HttpResponse =
                try {
                    client.get("$DEEZER_BASE$path") {
                        // Deezer localizes genres (and similar fields) from
                        // Accept-Language; tags must get the English names
                        // (Films/Games, Rap/Hip Hop, Pop, ...), never Spanish.
                        header(HttpHeaders.AcceptLanguage, "en")
                        if (noCache) header(HttpHeaders.CacheControl, "no-cache")
                        for ((key, value) in params) {
                            parameter(key, value)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw MusicCatalogException("Could not reach Deezer. Check your connection and try again.", e)
                }
            val text =
                try {
                    response.bodyAsText()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw MusicCatalogException("Could not read the Deezer response.", e)
                }
            val error = deezerError(text)
            if (error == null) {
                if (!response.status.value.let { it in 200..299 }) {
                    throw MusicCatalogException("Deezer returned HTTP ${response.status.value} for $path.")
                }
                return text
            }
            val (code, message) = error
            if (code == QUOTA_ERROR_CODE && !retriedQuota) {
                retriedQuota = true
                delay(QUOTA_RETRY_DELAY_MS)
                continue
            }
            if (code == QUOTA_ERROR_CODE) {
                throw MusicCatalogException("Deezer quota exceeded. Please wait a moment and try again.")
            }
            throw MusicCatalogException("Deezer error $code${message?.let { ": $it" }.orEmpty()}")
        }
    }

    private fun deezerError(text: String): Pair<Int, String?>? {
        val root =
            try {
                json.parseToJsonElement(text).jsonObject
            } catch (e: Exception) {
                return null
            }
        val error = root["error"]?.let { runCatching { it.jsonObject }.getOrNull() } ?: return null
        val code = (error["code"] as? JsonPrimitive)?.intOrNull ?: return null
        val message = (error["message"] as? JsonPrimitive)?.contentOrNull
        return code to message
    }

    private fun <T> decode(
        text: String,
        serializer: KSerializer<T>,
    ): T =
        try {
            json.decodeFromString(serializer, text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw MusicCatalogException("Unexpected Deezer response.", e)
        }

    private suspend fun fetchEmbed(
        kind: DownloadCollectionKind,
        id: String,
    ): String {
        val response =
            try {
                client.get("https://open.spotify.com/embed/${kind.name.lowercase()}/$id")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw MusicCatalogException("Could not reach Spotify to read this ${kind.name.lowercase()} link.", e)
            }
        return try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw MusicCatalogException("Could not read the Spotify ${kind.name.lowercase()} page.", e)
        }
    }

    // endregion

    // region link parsing

    private sealed interface LinkRef {
        data class Spotify(
            val kind: DownloadCollectionKind,
            val id: String,
        ) : LinkRef

        data class Deezer(
            val kind: DownloadCollectionKind,
            val id: Long,
        ) : LinkRef
    }

    private suspend fun parseLinkRef(input: String): LinkRef {
        val token =
            input
                .trim()
                .split(Regex("\\s+"))
                .firstOrNull { it.startsWith("http", ignoreCase = true) || it.startsWith("spotify:", ignoreCase = true) }
                ?: input.trim()
        if (token.isBlank()) throw unsupportedLink()
        if (token.startsWith("spotify:", ignoreCase = true)) {
            val parts =
                token
                    .removePrefix("spotify:")
                    .removePrefix("//")
                    .split(':')
                    .filter { it.isNotBlank() }
            val kindIndex = parts.indexOfFirst { kindOf(it) != null }
            if (kindIndex < 0) throw unsupportedLink()
            val kind = kindOf(parts[kindIndex]) ?: throw unsupportedLink()
            val id =
                parts
                    .getOrNull(kindIndex + 1)
                    ?.takeIf { it.matches(SPOTIFY_ID_REGEX) }
                    ?: throw unsupportedLink()
            return LinkRef.Spotify(kind, id)
        }
        val uri =
            try {
                URI(token)
            } catch (e: Exception) {
                throw unsupportedLink()
            }
        val host = uri.host?.lowercase() ?: throw unsupportedLink()
        val segments = uri.path?.split('/')?.filter { it.isNotEmpty() } ?: emptyList()
        return when (host) {
            "open.spotify.com" -> {
                val (kind, id) = kindAndId(segments) ?: throw unsupportedLink()
                if (!id.matches(SPOTIFY_ID_REGEX)) throw unsupportedLink()
                LinkRef.Spotify(kind, id)
            }

            "deezer.com",
            "www.deezer.com",
            -> {
                deezerRefFromSegments(segments) ?: throw unsupportedLink()
            }

            "deezer.page.link",
            "link.deezer.com",
            -> {
                deezerRefFromSegments(segments) ?: followShortDeezerLink(token) ?: throw unsupportedLink()
            }

            else -> {
                throw unsupportedLink()
            }
        }
    }

    private suspend fun followShortDeezerLink(startUrl: String): LinkRef.Deezer? {
        var current = startUrl
        repeat(MAX_REDIRECTS) {
            val response =
                try {
                    client.get(current)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw MusicCatalogException("Could not open this Deezer short link.", e)
                }
            val fromRequest =
                deezerRefFromUrl(
                    response.call.request.url
                        .toString(),
                )
            if (fromRequest != null) return fromRequest
            val location = response.headers[HttpHeaders.Location] ?: return null
            val next = resolveLocation(current, location)
            deezerRefFromUrl(next)?.let { return it }
            current = next
        }
        return null
    }

    private fun resolveLocation(
        current: String,
        location: String,
    ): String {
        if (location.startsWith("http", ignoreCase = true)) return location
        val base =
            try {
                val uri = URI(current)
                "${uri.scheme}://${uri.host}"
            } catch (e: Exception) {
                return location
            }
        return if (location.startsWith("/")) base + location else "$base/$location"
    }

    private fun deezerRefFromUrl(url: String): LinkRef.Deezer? {
        val segments =
            try {
                URI(url).path?.split('/')?.filter { it.isNotEmpty() }
            } catch (e: Exception) {
                null
            } ?: return null
        return deezerRefFromSegments(segments)
    }

    private fun deezerRefFromSegments(segments: List<String>): LinkRef.Deezer? {
        val (kind, id) = kindAndId(segments) ?: return null
        val numericId = id.toLongOrNull() ?: return null
        return LinkRef.Deezer(kind, numericId)
    }

    private fun kindAndId(segments: List<String>): Pair<DownloadCollectionKind, String>? {
        val index = segments.indexOfFirst { kindOf(it) != null }
        if (index < 0) return null
        val kind = kindOf(segments[index]) ?: return null
        val id = segments.getOrNull(index + 1) ?: return null
        return kind to id
    }

    private fun kindOf(segment: String): DownloadCollectionKind? =
        when (segment.lowercase()) {
            "track" -> DownloadCollectionKind.Track
            "album" -> DownloadCollectionKind.Album
            "playlist" -> DownloadCollectionKind.Playlist
            else -> null
        }

    private fun unsupportedLink(): IllegalArgumentException =
        IllegalArgumentException(
            "Unsupported link. Paste a Spotify or Deezer track, album or playlist link.",
        )

    private fun parseDeezerId(
        id: String,
        what: String,
    ): Long =
        id.trim().toLongOrNull()
            ?: throw IllegalArgumentException("Invalid Deezer $what id: $id")

    // endregion

    /**
     * Album genre names from the raw `genres` JSON (`{"data":[{"name":…}]}` on
     * `/album/{id}`; a bare array or plain strings are accepted too). Unknown
     * shapes degrade to an empty list instead of failing the album load.
     */
    private fun DeezerAlbumDetailDto.genreNames(): List<String> = genreNamesOf(genres)

    private fun genreNamesOf(element: JsonElement?): List<String> {
        val array =
            when (element) {
                null -> {
                    return emptyList()
                }

                else -> {
                    runCatching {
                        if (element is JsonPrimitive) {
                            emptyList()
                        } else {
                            (element.jsonObject["data"] ?: element).jsonArray
                        }
                    }.getOrElse { return emptyList() }
                }
            }
        return array.mapNotNull { item ->
            runCatching { item.jsonObject["name"]?.jsonPrimitive?.contentOrNull }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: runCatching { item.jsonPrimitive.contentOrNull }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
        }
    }

    private fun DeezerTrackDto.contributorsNames(): List<String>? {
        val contributors =
            contributors
                ?.filter { it.name.isNotBlank() && !it.isComposerRole() }
                ?: return null
        if (contributors.isEmpty()) return null
        val mains = contributors.filter { it.role.equals("Main", ignoreCase = true) }
        val rest = contributors.filterNot { it.role.equals("Main", ignoreCase = true) }
        return (mains + rest).map { it.name }.ifEmpty { null }
    }

    private fun DeezerTrackDto.contributorsComposerNames(): String? =
        contributors
            ?.filter { it.name.isNotBlank() && it.isComposerRole() }
            ?.map { it.name.trim() }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("; ")

    private fun DeezerContributorDto.isComposerRole(): Boolean = role?.trim()?.lowercase() in COMPOSER_ROLES

    private fun DeezerTrackDto.artistNames(): List<String> = contributorsNames() ?: listOfNotNull(artist?.name?.takeIf { it.isNotBlank() })

    private fun String?.yearOrNull(): Int? = this?.trim()?.take(4)?.toIntOrNull()

    /** Best-effort block: null on failure, cancellation always propagates. */
    private suspend fun <T> bestEffort(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private companion object {
        const val DEEZER_BASE = "https://api.deezer.com"
        const val SEARCH_PAGE_SIZE = 25
        const val TRACKS_PAGE_SIZE = 100
        const val BEST_MATCH_LIMIT = 10
        const val MAX_TRACKS = 10_000
        const val MAX_REDIRECTS = 5
        const val QUOTA_ERROR_CODE = 4
        const val QUOTA_RETRY_DELAY_MS = 5_000L
        val SPOTIFY_ID_REGEX = Regex("[A-Za-z0-9]+")
        val COMPOSER_ROLES = setOf("composer", "writer", "author", "lyricist")
    }
}
