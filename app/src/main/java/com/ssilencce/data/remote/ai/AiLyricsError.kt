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

package com.ssilencce.data.remote.ai

/**
 * Typed failures of the AI lyrics clients. Messages never contain API keys; [detail] values are
 * sanitized and bounded by the clients.
 */
sealed class AiLyricsError : Exception() {
    /** Feature disabled, endpoint/model invalid or no usable key for that host. */
    data object NotConfigured : AiLyricsError()

    /** HTTP 401 or 403: the provider rejected the API key. */
    data object Unauthorized : AiLyricsError()

    /** HTTP 429; [retryAfterSeconds] comes from the Retry-After header when present. */
    data class RateLimited(
        val retryAfterSeconds: Long?,
    ) : AiLyricsError()

    /** HTTP 413 or the prepared upload still exceeds the upload limit. */
    data object TooLarge : AiLyricsError()

    /** HTTP 400: the model or a request parameter (for example response_format) was rejected. */
    data class UnsupportedModelOrParameter(
        val detail: String? = null,
    ) : AiLyricsError()

    /** Other non-success HTTP status (for example 404 or 422). */
    data class HttpError(
        val statusCode: Int,
        val detail: String? = null,
    ) : AiLyricsError()

    data object Offline : AiLyricsError()

    data object Timeout : AiLyricsError()

    data class ServerError(
        val statusCode: Int,
    ) : AiLyricsError()

    data object MalformedResponse : AiLyricsError()

    /** Local audio preparation failed (unreadable source or Transformer encode error). */
    data class AudioProcessingFailed(
        val detail: String? = null,
    ) : AiLyricsError()

    data class Unexpected(
        val detail: String? = null,
    ) : AiLyricsError()
}

sealed interface AiResult<out T> {
    data class Success<T>(
        val value: T,
    ) : AiResult<T>

    data class Failure(
        val error: AiLyricsError,
    ) : AiResult<Nothing>
}

fun <T> AiResult<T>.valueOrNull(): T? = (this as? AiResult.Success)?.value

fun AiResult<*>.errorOrNull(): AiLyricsError? = (this as? AiResult.Failure)?.error
