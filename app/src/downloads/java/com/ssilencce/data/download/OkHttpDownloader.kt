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

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.util.concurrent.TimeUnit

/**
 * NewPipeExtractor [Downloader] backed by the app's OkHttp stack.
 *
 * The passed client comes from `provideOkHttp` in `KtorClient.kt`. Its shared application
 * interceptors (notably the interceptor that appends a JSON `Content-Type` to every request)
 * and its disk cache are stripped on a derived copy: YouTube GET/POST requests must not carry
 * a stray Content-Type or reuse stale Deezer/Last.fm cache rules, and player requests must
 * never be served from a cache. Connect/read/write timeouts are raised as well because the
 * app-wide 5 s read timeout is too tight for YouTube page/JSON responses; the overall
 * per-call bound keeps a slow-drip response from resetting the read timeout forever.
 *
 * Headers requested by the extractor are forwarded as-is. When the extractor did not set a
 * `User-Agent` (its Innertube clients set their own, and those must not be clobbered), a
 * desktop Firefox user agent is added, as the downloads brief requires.
 */
class OkHttpDownloader(
    baseClient: OkHttpClient,
) : Downloader() {
    private val client: OkHttpClient =
        baseClient
            .newBuilder()
            .apply {
                interceptors().clear()
                networkInterceptors().clear()
                cache(null)
                connectTimeout(15, TimeUnit.SECONDS)
                readTimeout(20, TimeUnit.SECONDS)
                writeTimeout(20, TimeUnit.SECONDS)
                // Overall per-call bound: without it a slow-drip response resets
                // the read timeout forever and the extractor call never returns
                // (the match stage then appears stuck for good).
                callTimeout(60, TimeUnit.SECONDS)
            }.build()

    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder().url(request.url())
        var hasUserAgent = false
        var contentType: String? = null
        request.headers()?.forEach { (name, values) ->
            if (name.equals("User-Agent", ignoreCase = true)) hasUserAgent = true
            if (name.equals("Content-Type", ignoreCase = true)) contentType = values.firstOrNull()
            values.forEach { value -> builder.header(name, value) }
        }
        if (!hasUserAgent) {
            builder.header("User-Agent", DESKTOP_USER_AGENT)
        }

        val method = request.httpMethod().uppercase()
        val bodyBytes = request.dataToSend() ?: ByteArray(0)
        val mediaType = contentType?.toMediaTypeOrNull()
        when (method) {
            "GET" -> builder.get()
            "HEAD" -> builder.head()
            "POST" -> builder.post(bodyBytes.toRequestBody(mediaType))
            else -> builder.method(method, bodyBytes.toRequestBody(mediaType))
        }

        client.newCall(builder.build()).execute().use { response ->
            val headers = mutableMapOf<String, MutableList<String>>()
            response.headers.forEach { (name, value) ->
                headers.getOrPut(name) { mutableListOf() }.add(value)
            }
            val body = if (method == "HEAD") "" else response.body?.string().orEmpty()
            return Response(
                response.code,
                response.message,
                headers,
                body,
                response.request.url.toString(),
            )
        }
    }

    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64; rv:128.0) Gecko/20100101 Firefox/128.0"
    }
}
