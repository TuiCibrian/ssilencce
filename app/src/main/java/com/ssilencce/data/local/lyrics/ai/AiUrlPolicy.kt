/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.local.lyrics.ai

import com.ssilencce.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/** Why an AI provider base URL was rejected. */
enum class AiUrlError {
    Empty,
    Malformed,
    SchemeNotAllowed,
    InsecureHttpNotAllowed,
    CredentialsNotAllowed,
    QueryOrFragmentNotAllowed,
}

sealed interface AiUrlValidation {
    /** [url] has no trailing slash; [origin] is the scheme/host/port the API key is bound to. */
    data class Valid(
        val url: String,
        val origin: String,
        val host: String,
    ) : AiUrlValidation

    data class Invalid(
        val error: AiUrlError,
    ) : AiUrlValidation
}

/**
 * Shared AI lyrics URL contract: HTTPS only, with the sole debug-build exception of
 * `http://10.0.2.2` for the emulator QA mock server. A trailing slash is normalized away so
 * endpoints can be appended as `"$base/audio/transcriptions"`.
 */
object AiUrlPolicy {
    const val QA_MOCK_HOST = "10.0.2.2"

    fun validate(raw: String?): AiUrlValidation {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return AiUrlValidation.Invalid(AiUrlError.Empty)
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return AiUrlValidation.Invalid(AiUrlError.Malformed)
        }
        val parsed = trimmed.toHttpUrlOrNull() ?: return AiUrlValidation.Invalid(AiUrlError.Malformed)
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
            return AiUrlValidation.Invalid(AiUrlError.CredentialsNotAllowed)
        }
        if (parsed.encodedQuery != null || parsed.encodedFragment != null) {
            return AiUrlValidation.Invalid(AiUrlError.QueryOrFragmentNotAllowed)
        }
        val scheme = parsed.scheme.lowercase(Locale.ROOT)
        val allowed =
            when (scheme) {
                "https" -> true
                "http" -> BuildConfig.DEBUG && parsed.host.equals(QA_MOCK_HOST, ignoreCase = true)
                else -> false
            }
        if (!allowed) {
            val error = if (scheme == "http") AiUrlError.InsecureHttpNotAllowed else AiUrlError.SchemeNotAllowed
            return AiUrlValidation.Invalid(error)
        }
        val defaultPort = if (scheme == "https") 443 else 80
        val host = parsed.host.lowercase(Locale.ROOT)
        val origin =
            buildString {
                append(scheme)
                append("://")
                append(host)
                if (parsed.port != defaultPort) {
                    append(':')
                    append(parsed.port)
                }
            }
        val normalized = parsed.toString().trimEnd('/')
        return AiUrlValidation.Valid(url = normalized, origin = origin, host = host)
    }

    /** Validated base URL without a trailing slash, or null when [raw] is not allowed. */
    fun normalize(raw: String?): String? = (validate(raw) as? AiUrlValidation.Valid)?.url

    /** Validated origin used to bind credentials to a host (scheme + host + effective port). */
    fun originOf(raw: String?): String? = (validate(raw) as? AiUrlValidation.Valid)?.origin

    /** Trims outer whitespace and trailing slashes for persistence (even while the URL is invalid). */
    fun trimForStorage(raw: String): String = raw.trim().trimEnd('/')
}
