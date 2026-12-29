/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.ssilencce.core.model.download

import java.io.File

/**
 * The single output-path rule shared by the download pipeline and the
 * review/form previews (run-12 wiring + fw, two folder options in fw2):
 * `<artist>/<album>/<title>.mp3` under the chosen output root, with the
 * artist and album segments independently optional (neither -> `<title>.mp3`
 * directly in the root). Artist folder name = album artist (3A), falling back
 * to the track artist; the name is the first segment before `/` or `,`.
 * Segments are sanitized identically everywhere so the preview and the real
 * file always agree, and the absolute path is canonically contained in the root.
 */
object DownloadOutputPaths {
    const val UNKNOWN_ARTIST_SEGMENT = "Unknown Artist"
    const val UNKNOWN_ALBUM_SEGMENT = "Unknown Album"
    const val UNKNOWN_TITLE_SEGMENT = "Unknown Title"

    private const val MAX_SEGMENT_LENGTH = 100
    private val ILLEGAL_FILENAME_CHARS = Regex("[\\/:*?\"<>|\\u0000-\\u001F]")
    private val WHITESPACE_RUN = Regex("\\s+")

    /** Sanitizes one path segment; dot/empty results fall back so untrusted metadata can never traverse. */
    fun sanitizeSegment(
        raw: String?,
        fallback: String,
    ): String {
        if (raw.isNullOrBlank()) return fallback
        val cleaned =
            raw
                .replace(ILLEGAL_FILENAME_CHARS, "-")
                .replace(WHITESPACE_RUN, " ")
                .trim(' ', '.')
        val segment =
            if (cleaned.isBlank() || cleaned == "." || cleaned == "..") fallback else cleaned
        return segment
            .take(MAX_SEGMENT_LENGTH)
            .trim(' ', '.')
            .ifBlank { fallback }
    }

    /**
     * Artist folder name (3A): the album artist's first segment before `/` or
     * `,`, falling back to the track artist, sanitized.
     */
    fun mainArtistSegment(metadata: DownloadTrackMetadata): String {
        val raw =
            metadata.albumArtist?.takeIf { it.isNotBlank() }
                ?: metadata.artists.firstOrNull()?.takeIf { it.isNotBlank() }
        val main =
            raw
                ?.substringBefore('/')
                ?.substringBefore(',')
                ?.trim()
        return sanitizeSegment(main, UNKNOWN_ARTIST_SEGMENT)
    }

    fun albumSegment(metadata: DownloadTrackMetadata): String = sanitizeSegment(metadata.album, UNKNOWN_ALBUM_SEGMENT)

    fun titleSegment(metadata: DownloadTrackMetadata): String = sanitizeSegment(metadata.title, UNKNOWN_TITLE_SEGMENT)

    /**
     * Relative output path for [metadata] (no root) under the two independent
     * folder flags: any combination of `<artist>/`, `<album>/` and the file.
     */
    fun relativePath(
        metadata: DownloadTrackMetadata,
        createArtistFolder: Boolean = metadata.effectiveCreateArtistFolder,
        createAlbumFolder: Boolean = metadata.createAlbumFolder,
    ): String {
        val segments = mutableListOf<String>()
        if (createArtistFolder) segments += mainArtistSegment(metadata)
        if (createAlbumFolder) segments += albumSegment(metadata)
        segments += "${titleSegment(metadata)}.mp3"
        return segments.joinToString("/")
    }

    /**
     * Absolute output path under [rootPath]: the sanitized relative path,
     * canonically contained in the root (unknown-segment fallback when
     * containment cannot be proven, so untrusted metadata can never escape).
     */
    fun absolutePath(
        rootPath: String,
        metadata: DownloadTrackMetadata,
        createArtistFolder: Boolean = metadata.effectiveCreateArtistFolder,
        createAlbumFolder: Boolean = metadata.createAlbumFolder,
    ): String {
        val root = File(rootPath).let { runCatching { it.canonicalFile }.getOrDefault(it.absoluteFile) }

        fun build(
            artist: String,
            albumName: String,
            trackTitle: String,
        ): File {
            var dir = root
            if (createArtistFolder) dir = File(dir, artist)
            if (createAlbumFolder) dir = File(dir, albumName)
            return File(dir, "$trackTitle.mp3")
        }

        fun withinRoot(candidate: File): Boolean {
            val candidatePath = runCatching { candidate.canonicalFile }.getOrDefault(candidate.absoluteFile).path
            return candidatePath.startsWith(root.path + File.separator)
        }

        val primary = build(mainArtistSegment(metadata), albumSegment(metadata), titleSegment(metadata))
        if (withinRoot(primary)) return primary.path
        val fallback = build(UNKNOWN_ARTIST_SEGMENT, UNKNOWN_ALBUM_SEGMENT, UNKNOWN_TITLE_SEGMENT)
        if (withinRoot(fallback)) return fallback.path
        return File(root, "$UNKNOWN_TITLE_SEGMENT.mp3").path
    }
}
