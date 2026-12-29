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
import android.net.Uri
import com.ssilencce.data.local.lyrics.ai.AiCredentialKind
import com.ssilencce.data.local.lyrics.ai.AiCredentialStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettings
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettingsStore
import com.ssilencce.data.local.lyrics.ai.AiUrlPolicy
import com.ssilencce.data.local.lyrics.ai.AiUrlValidation
import com.ssilencce.data.local.lyrics.ai.AudioUploadPreparer
import com.ssilencce.data.local.lyrics.ai.PreparedAudioUpload
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.content.PartData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.io.asSource
import kotlinx.io.buffered
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.io.FilterInputStream
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

data class TranscriptionSegment(
    val text: String,
    val startSeconds: Double,
    val endSeconds: Double,
)

data class TranscriptionWord(
    val word: String,
    val startSeconds: Double,
    val endSeconds: Double,
)

/**
 * Result of one transcription call. When the provider returned text without timestamps,
 * [segments] is empty and [words] is null so the caller can store plain lyrics and never invent
 * timestamps.
 */
data class TranscriptionResult(
    val text: String,
    val language: String? = null,
    val segments: List<TranscriptionSegment> = emptyList(),
    val words: List<TranscriptionWord>? = null,
) {
    val hasTimestamps: Boolean
        get() = segments.isNotEmpty() || !words.isNullOrEmpty()
}

/**
 * Transcribes an audio file with an OpenAI-compatible `POST {base}/audio/transcriptions`
 * endpoint. Requests `verbose_json` with segment and word timestamps and retries once with `json`
 * (text only) when the model rejects `verbose_json`.
 */
class TranscriptionClient(
    private val context: Context,
    private val httpClient: AiHttpClient,
    private val settingsStore: AiLyricsSettingsStore,
    private val credentialStore: AiCredentialStore,
    private val uploadPreparer: AudioUploadPreparer,
) {
    suspend fun transcribe(
        audioUri: Uri,
        settings: AiLyricsSettings = settingsStore.load(),
        onUploading: (() -> Unit)? = null,
        onUploadFinished: (() -> Unit)? = null,
    ): AiResult<TranscriptionResult> {
        val base =
            AiUrlPolicy.validate(settings.transcriptionBaseUrl) as? AiUrlValidation.Valid
                ?: return AiResult.Failure(AiLyricsError.NotConfigured)
        val model = settings.transcriptionModel.trim()
        if (!settings.enabled || model.isEmpty()) {
            return AiResult.Failure(AiLyricsError.NotConfigured)
        }
        val apiKey =
            credentialStore.readKey(AiCredentialKind.Transcription, base.origin)
                ?: return AiResult.Failure(AiLyricsError.NotConfigured)
        if (!isNetworkAvailable(context)) {
            return AiResult.Failure(AiLyricsError.Offline)
        }
        val upload =
            try {
                when (val prepared = uploadPreparer.prepare(audioUri)) {
                    is AiResult.Failure -> return prepared
                    is AiResult.Success -> prepared.value
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                return AiResult.Failure(AiLyricsError.AudioProcessingFailed(throwable.javaClass.simpleName))
            }
        return try {
            val verbose =
                requestTranscription(
                    base.url,
                    apiKey,
                    model,
                    settings,
                    upload,
                    verbose = true,
                    onUploading = onUploading,
                    onUploadFinished = onUploadFinished,
                )
            if (verbose is AiResult.Failure && verbose.error is AiLyricsError.UnsupportedModelOrParameter) {
                requestTranscription(
                    base.url,
                    apiKey,
                    model,
                    settings,
                    upload,
                    verbose = false,
                    onUploading = onUploading,
                    onUploadFinished = onUploadFinished,
                )
            } else {
                verbose
            }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                upload.close()
            }
        }
    }

    private suspend fun requestTranscription(
        baseUrl: String,
        apiKey: String,
        model: String,
        settings: AiLyricsSettings,
        upload: PreparedAudioUpload,
        verbose: Boolean,
        onUploading: (() -> Unit)?,
        onUploadFinished: (() -> Unit)?,
    ): AiResult<TranscriptionResult> =
        try {
            onUploading?.invoke()
            httpClient.client
                .preparePost("$baseUrl/audio/transcriptions") {
                    header(HttpHeaders.Authorization, "Bearer $apiKey")
                    setBody(
                        MultiPartFormDataContent(
                            transcriptionForm(settings, model, upload, verbose, onUploadFinished),
                        ),
                    )
                }.execute { response ->
                    if (response.status.value in 200..299) {
                        val bytes = response.bodyAsChannel().readBoundedBytes(AiHttpClient.MAX_RESPONSE_BYTES)
                        val body = bytes?.let { String(it, Charsets.UTF_8) }
                        if (body == null) {
                            AiResult.Failure(AiLyricsError.MalformedResponse)
                        } else {
                            parseTranscriptionResponse(body, verbose)
                        }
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

    private fun transcriptionForm(
        settings: AiLyricsSettings,
        model: String,
        upload: PreparedAudioUpload,
        verbose: Boolean,
        onUploadFinished: (() -> Unit)?,
    ): List<PartData> =
        formData {
            append("model", model)
            append("response_format", if (verbose) "verbose_json" else "json")
            if (verbose) {
                append("timestamp_granularities[]", "segment")
                append("timestamp_granularities[]", "word")
            }
            settings.languageCode?.let { code ->
                val field = if (model.startsWith("gpt-transcribe", ignoreCase = true)) "languages[]" else "language"
                append(field, code)
            }
            append(
                "file",
                InputProvider(size = upload.sizeBytes) {
                    val stream =
                        if (onUploadFinished == null) {
                            upload.openStream()
                        } else {
                            upload.openStream().notifyOnEnd(onUploadFinished)
                        }
                    stream.asSource().buffered()
                },
                Headers.build {
                    append(HttpHeaders.ContentType, upload.mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=\"${upload.fileName.replace("\"", "")}\"")
                },
            )
        }
}

private fun InputStream.notifyOnEnd(onEnd: () -> Unit): InputStream {
    val notified = AtomicBoolean(false)

    fun observe(read: Int): Int {
        if (read < 0 && notified.compareAndSet(false, true)) onEnd()
        return read
    }
    return object : FilterInputStream(this) {
        override fun read(): Int = observe(super.read())

        override fun read(buffer: ByteArray): Int = observe(super.read(buffer))

        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int = observe(super.read(buffer, offset, length))
    }
}

private val transcriptionJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = false
        explicitNulls = false
    }

internal fun parseTranscriptionResponse(
    body: String,
    verbose: Boolean,
): AiResult<TranscriptionResult> =
    try {
        val root =
            transcriptionJson.parseToJsonElement(body) as? JsonObject
                ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
        val text = root.stringField("text")
        val language = root.stringField("language") ?: root.firstLanguageCode()
        if (!verbose) {
            val resolvedText = text ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
            AiResult.Success(TranscriptionResult(text = resolvedText, language = language))
        } else {
            val segmentsElement = root["segments"]
            val segments = ArrayList<TranscriptionSegment>()
            if (segmentsElement is JsonArray) {
                for (element in segmentsElement) {
                    val item = element as? JsonObject ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                    val start = item.numberField("start") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                    val end = item.numberField("end") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                    val segmentText = item.stringField("text") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                    segments.add(TranscriptionSegment(text = segmentText, startSeconds = start, endSeconds = end))
                }
            } else if (segmentsElement != null && segmentsElement !is JsonNull) {
                return AiResult.Failure(AiLyricsError.MalformedResponse)
            }
            val wordsElement = root["words"]
            val words: List<TranscriptionWord>? =
                when {
                    wordsElement == null || wordsElement is JsonNull -> {
                        null
                    }

                    wordsElement is JsonArray -> {
                        val parsed = ArrayList<TranscriptionWord>(wordsElement.size)
                        for (element in wordsElement) {
                            val item = element as? JsonObject ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                            val word = item.stringField("word") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                            val start = item.numberField("start") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                            val end = item.numberField("end") ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
                            parsed.add(TranscriptionWord(word = word, startSeconds = start, endSeconds = end))
                        }
                        parsed
                    }

                    else -> {
                        return AiResult.Failure(AiLyricsError.MalformedResponse)
                    }
                }
            val resolvedText =
                text
                    ?: segments.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.text.trim() }
                    ?: return AiResult.Failure(AiLyricsError.MalformedResponse)
            AiResult.Success(
                TranscriptionResult(
                    text = resolvedText,
                    language = language,
                    segments = segments,
                    words = words,
                ),
            )
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: SerializationException) {
        AiResult.Failure(AiLyricsError.MalformedResponse)
    } catch (_: IllegalArgumentException) {
        AiResult.Failure(AiLyricsError.MalformedResponse)
    }

private fun JsonObject.stringField(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonObject.numberField(key: String): Double? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull

private fun JsonObject.firstLanguageCode(): String? {
    val languages = this["languages"] as? JsonArray ?: return null
    val first = languages.firstOrNull() ?: return null
    return when (first) {
        is JsonObject -> {
            first.stringField("code") ?: first.stringField("language")
        }

        is JsonPrimitive -> {
            first.takeIf { it.isString }?.content
        }

        else -> {
            null
        }
    }
}
