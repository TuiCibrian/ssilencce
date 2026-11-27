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

package com.ssilencce.util

import com.ssilencce.core.model.tag.WebsiteInfoMode

/**
 * Display-only removal of promotional website values from tag text.
 *
 * Values such as `https://example.com`, `www.example.com`, and bare domains (with or without a
 * surrounding bracket frame) are removed from the rendered title, artist, and album strings. The
 * underlying [com.ssilencce.data.model.Song] tags are never modified, so tag editing and scrobbling
 * continue to use the original values.
 */
object TagWebsiteFilter {
    private const val TLDS =
        "com|net|org|edu|gov|mil|int|info|biz|name|mobi|io|co|me|tv|fm|ly|to|cc|ws|xyz|site|online|store|app|dev|link|music|band|" +
            "ru|de|uk|fr|es|it|nl|pl|br|jp|cn|au|ca|us|eu|mx|ar|cl|se|no|dk|fi|cz|sk|hu|ro|gr|tr|il|in|id|kr|tw|hk|sg|my|th|vn|ph|za|nz|ie|pt|ch|at|be"

    private val bracketedWebsite =
        Regex(
            """[\[\(\{<【]\s*(?:(?:https?://|ftp://|www\.)[^\s\]\)\}>】]*)\s*[\]\)\}>】]""",
            RegexOption.IGNORE_CASE,
        )
    private val urlToken = Regex("""\b(?:https?://|ftp://)[^\s<>"'\]\)\}]+""", RegexOption.IGNORE_CASE)
    private val wwwToken = Regex("""(?<![\p{L}\p{N}_])www\.[^\s<>"'\]\)\}]+""", RegexOption.IGNORE_CASE)
    private val bareDomain =
        Regex(
            """(?<![\p{L}\p{N}_.])(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+(?:$TLDS)\b(?:/[^\s<>"']*)?""",
            RegexOption.IGNORE_CASE,
        )
    private val emptyBrackets = Regex("""[\[\(\{<【]\s*[\]\)\}>】]""")
    private val spaceAfterOpening = Regex("""([\[\(\{<【])\s+""")
    private val spaceBeforeClosing = Regex("""\s+([\]\)\}>】])""")
    private val repeatedWhitespace = Regex("""\s{2,}""")
    private val edgeSeparators = Regex("""^[\s\-–—|/•,:;]+|[\s\-–—|/•,:;]+$""")

    var mode: WebsiteInfoMode
        get() = Preferences.hideWebsiteInfoMode
        set(value) {
            Preferences.hideWebsiteInfoMode = value
        }

    fun forEverywhere(text: String?): String? = if (mode == WebsiteInfoMode.EVERYWHERE) sanitize(text) else text

    fun forNowPlaying(text: String?): String? = if (mode == WebsiteInfoMode.OFF) text else sanitize(text)

    fun sanitize(text: String?): String? {
        if (text.isNullOrBlank()) return text
        var result: String = text
        var changed = false

        fun replace(
            pattern: Regex,
            replacement: String = " ",
        ) {
            val replaced = pattern.replace(result, replacement)
            if (replaced != result) {
                changed = true
                result = replaced
            }
        }

        replace(bracketedWebsite)
        replace(urlToken)
        replace(wwwToken)
        replace(bareDomain)
        if (!changed) return text

        replace(emptyBrackets)
        replace(spaceAfterOpening, "$1")
        replace(spaceBeforeClosing, "$1")
        replace(repeatedWhitespace)
        result = result.trim()
        result = edgeSeparators.replace(result, "").trim()
        return result
    }
}
