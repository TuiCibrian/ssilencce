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

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Dedicated HTTP client for the AI lyrics providers. It deliberately does not reuse the shared
 * OkHttp client: that one forces a JSON Content-Type (which breaks multipart uploads), caches
 * responses and times out after 5 seconds. This client has no cache, no interceptors, no logging,
 * no redirects (so the Authorization header is never forwarded to another host) and long
 * upload/read timeouts suited to a whole song.
 */
class AiHttpClient {
    private val okHttpClient: OkHttpClient =
        OkHttpClient
            .Builder()
            .cache(null)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    val client: HttpClient =
        HttpClient(OkHttp) {
            engine {
                preconfigured = okHttpClient
            }
            expectSuccess = false
            followRedirects = false
            install(HttpTimeout) {
                requestTimeoutMillis = CALL_TIMEOUT_SECONDS * 1_000L
                connectTimeoutMillis = CONNECT_TIMEOUT_SECONDS * 1_000L
                socketTimeoutMillis = IO_TIMEOUT_SECONDS * 1_000L
            }
        }

    companion object {
        const val CONNECT_TIMEOUT_SECONDS = 30L
        const val IO_TIMEOUT_SECONDS = 300L
        const val CALL_TIMEOUT_SECONDS = 1_200L
        const val MAX_ERROR_BODY_BYTES = 64 * 1024
        const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
    }
}

/** Reads at most [maxBytes] from the channel; returns null when the body exceeds the bound. */
internal suspend fun ByteReadChannel.readBoundedBytes(maxBytes: Int): ByteArray? {
    val output = ByteArrayOutputStream(minOf(maxBytes, 16 * 1024))
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (true) {
        currentCoroutineContext().ensureActive()
        val read = readAvailable(buffer, 0, buffer.size)
        if (read < 0) break
        if (read == 0) continue
        total += read
        if (total > maxBytes) return null
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

internal suspend fun readErrorDetail(
    response: HttpResponse,
    secret: String? = null,
    maxBytes: Int = AiHttpClient.MAX_ERROR_BODY_BYTES,
): String? {
    val raw =
        try {
            val bytes = response.bodyAsChannel().readBoundedBytes(maxBytes) ?: return null
            String(bytes, Charsets.UTF_8)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            return null
        }
    val message =
        try {
            val root = Json.parseToJsonElement(raw) as? JsonObject
            val error = root?.get("error")
            val fromError =
                when (error) {
                    is JsonObject -> (error["message"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                    is JsonPrimitive -> error.takeIf { it.isString }?.content
                    else -> null
                }
            fromError
                ?: (root?.get("message") as? JsonPrimitive)?.takeIf { it.isString }?.content
                ?: (root?.get("detail") as? JsonPrimitive)?.takeIf { it.isString }?.content
        } catch (_: Throwable) {
            null
        }
    return sanitizeDetail(message?.takeIf { it.isNotBlank() } ?: raw, secret)
}

internal fun mapHttpStatusError(
    statusCode: Int,
    retryAfterHeader: String?,
    detail: String?,
): AiLyricsError =
    when {
        statusCode == 401 || statusCode == 403 -> {
            AiLyricsError.Unauthorized
        }

        statusCode == 429 -> {
            AiLyricsError.RateLimited(parseRetryAfterSeconds(retryAfterHeader))
        }

        statusCode == 413 -> {
            AiLyricsError.TooLarge
        }

        statusCode == 400 -> {
            AiLyricsError.UnsupportedModelOrParameter(detail)
        }

        statusCode in 500..599 -> {
            AiLyricsError.ServerError(statusCode)
        }

        else -> {
            AiLyricsError.HttpError(statusCode, detail)
        }
    }

internal fun parseRetryAfterSeconds(
    value: String?,
    nowMillis: Long = System.currentTimeMillis(),
): Long? {
    val trimmed = value?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    trimmed.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
    return runCatching {
        val target = ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
        ((target - nowMillis + 999L) / 1_000L).coerceAtLeast(0L)
    }.getOrNull()
}

internal fun mapThrowable(
    throwable: Throwable,
    secret: String? = null,
): AiLyricsError {
    if (throwable is CancellationException) throw throwable
    val chain = generateSequence(throwable) { it.cause }.take(10).toList()
    if (chain.any {
            it is HttpRequestTimeoutException ||
                it is SocketTimeoutException ||
                (it is InterruptedIOException && it.message?.contains("timeout", ignoreCase = true) == true)
        }
    ) {
        return AiLyricsError.Timeout
    }
    if (chain.any {
            it is UnknownHostException ||
                it is ConnectException ||
                it is NoRouteToHostException ||
                it is SocketException ||
                it is IOException
        }
    ) {
        return AiLyricsError.Offline
    }
    if (chain.any { it is SerializationException || it is IllegalArgumentException }) {
        return AiLyricsError.MalformedResponse
    }
    return AiLyricsError.Unexpected(sanitizeDetail(throwable.javaClass.simpleName, secret))
}

internal fun sanitizeDetail(
    raw: String?,
    secret: String?,
): String? {
    if (raw.isNullOrBlank()) return null
    var cleaned = raw
    if (!secret.isNullOrBlank()) {
        cleaned = cleaned.replace(secret, "[redacted]")
    }
    cleaned = cleaned.replace(Regex("\\s+"), " ").trim()
    if (cleaned.isEmpty()) return null
    return cleaned.take(300)
}

internal fun isNetworkAvailable(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
