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
import com.ssilencce.data.local.lyrics.ai.AiCredentialKind
import com.ssilencce.data.local.lyrics.ai.AiCredentialStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettings
import com.ssilencce.data.local.lyrics.ai.AiUrlPolicy
import com.ssilencce.data.local.lyrics.ai.AiUrlValidation
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Free connectivity check for the AI lyrics providers: an authenticated `GET {base}/models`.
 * It never uploads audio or lyrics and maps failures to the same [AiLyricsError] values as the
 * real clients. The key lookup is origin-bound, so a key saved for another host is never sent.
 * Key lookup, the request, bounded error-body reads and error parsing all run on
 * [Dispatchers.IO]; a 2xx answer is accepted from its status without reading the body.
 */
class AiConnectionTester(
    private val context: Context,
    private val httpClient: AiHttpClient,
    private val credentialStore: AiCredentialStore,
) {
    suspend fun testTranscription(settings: AiLyricsSettings): AiResult<Unit> =
        test(
            baseUrl = settings.transcriptionBaseUrl,
            keyKind = AiCredentialKind.Transcription,
        )

    suspend fun testCorrection(settings: AiLyricsSettings): AiResult<Unit> =
        test(
            baseUrl = settings.correctionBaseUrl,
            keyKind =
                if (settings.correctionUsesTranscriptionKey) {
                    AiCredentialKind.Transcription
                } else {
                    AiCredentialKind.Correction
                },
        )

    private suspend fun test(
        baseUrl: String,
        keyKind: AiCredentialKind,
    ): AiResult<Unit> =
        withContext(Dispatchers.IO) {
            val base =
                AiUrlPolicy.validate(baseUrl) as? AiUrlValidation.Valid
                    ?: return@withContext AiResult.Failure(AiLyricsError.NotConfigured)
            val apiKey =
                credentialStore.readKeyForOrigin(keyKind, base.origin)
                    ?: return@withContext AiResult.Failure(AiLyricsError.NotConfigured)
            if (!isNetworkAvailable(context)) return@withContext AiResult.Failure(AiLyricsError.Offline)
            try {
                httpClient.client
                    .prepareGet("${base.url}/models") {
                        header(HttpHeaders.Authorization, "Bearer $apiKey")
                    }.execute { response ->
                        if (response.status.value in 200..299) {
                            // Only the status matters; execute cancels the unread success body.
                            AiResult.Success(Unit)
                        } else {
                            val detail = readErrorDetail(response, secret = apiKey)
                            AiResult.Failure(
                                mapHttpStatusError(
                                    statusCode = response.status.value,
                                    retryAfterHeader = response.headers["Retry-After"],
                                    detail = detail,
                                ),
                            )
                        }
                    }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                AiResult.Failure(mapThrowable(throwable, apiKey))
            }
        }
}
