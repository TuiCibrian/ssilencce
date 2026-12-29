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

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Single YouTube link/id parser shared by the matcher and the download
 * pipeline (run 12 fw3). Accepts every public YouTube URL shape: youtu.be
 * short links, youtube.com / www.youtube.com / m.youtube.com /
 * music.youtube.com watch links (with any query order, `list`, `start_radio`,
 * `si` and other parameters, plus fragments), /shorts/, /embed/, /live/, /v/
 * and youtube-nocookie.com links, scheme-less links, links embedded in shared
 * text and bare ids. Video ids keep their leading `_` / `-` characters.
 */
internal object YouTubeUrlParser {
    private val VIDEO_ID_REGEX = Regex("[A-Za-z0-9_-]{6,20}")

    /** Matches a YouTube URL token inside arbitrary shared text. */
    private val URL_REGEX =
        Regex(
            "(?i)(?<![a-z0-9-])(?:https?://)?(?:[a-z0-9-]+\\.)*(?:youtube\\.com|youtu\\.be|youtube-nocookie\\.com)(?:[/?#][^\\s\"'<>]*)",
        )

    private const val TRAILING_PUNCTUATION = ".,;)]}>\"'»"
    private const val SCHEME_REGEX = "(?i)^https?://"
    private val SHORT_PATH_PREFIXES = setOf("shorts", "embed", "live", "v", "e")

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.contains('/') &&
            !trimmed.contains('?') &&
            !trimmed.contains('#') &&
            !trimmed.contains('.')
        ) {
            return trimmed.takeIf { VIDEO_ID_REGEX.matches(it) }
        }
        val token =
            URL_REGEX
                .find(trimmed)
                ?.value
                ?.trimEnd { it in TRAILING_PUNCTUATION }
                ?: return null
        return extractVideoIdFromToken(token)
    }

    private fun extractVideoIdFromToken(rawToken: String): String? {
        val withoutScheme = rawToken.replaceFirst(Regex(SCHEME_REGEX), "")
        var authorityEnd = withoutScheme.length
        for (index in withoutScheme.indices) {
            val character = withoutScheme[index]
            if (character == '/' || character == '?' || character == '#') {
                authorityEnd = index
                break
            }
        }
        val host =
            withoutScheme
                .substring(0, authorityEnd)
                .substringBefore('@')
                .substringBefore(':')
                .lowercase()
        val validHost =
            host == "youtu.be" ||
                host == "youtube.com" ||
                host == "youtube-nocookie.com" ||
                host.endsWith(".youtube.com") ||
                host.endsWith(".youtube-nocookie.com")
        if (!validHost) return null

        val rest = withoutScheme.substring(authorityEnd)
        val withoutFragment = rest.substringBefore('#')
        val pathPart = withoutFragment.substringBefore('?')
        val queryPart = withoutFragment.substringAfter('?', "")
        val segments = pathPart.split('/').filter { it.isNotEmpty() }

        if (host == "youtu.be") {
            val first = segments.firstOrNull()
            return if (first == "watch") {
                queryParameter(queryPart, "v")?.let(::validId)
            } else {
                validId(first)
            }
        }

        val pathVideoId =
            when {
                segments.firstOrNull() == "watch" -> null
                segments.firstOrNull() in SHORT_PATH_PREFIXES -> validId(segments.getOrNull(1))
                else -> null
            }
        if (pathVideoId != null) return pathVideoId
        return queryParameter(queryPart, "v")?.let(::validId)
    }

    private fun queryParameter(
        query: String,
        name: String,
    ): String? =
        query
            .split('&')
            .firstOrNull { part ->
                part.substringBefore('=').equals(name, ignoreCase = true) && part.contains('=')
            }?.substringAfter('=')
            ?.let { value ->
                runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
            }

    private fun validId(raw: String?): String? = raw?.trim()?.takeIf { VIDEO_ID_REGEX.matches(it) }

    fun canonicalWatchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    fun canonicalMusicUrl(videoId: String): String = "https://music.youtube.com/watch?v=$videoId"
}
