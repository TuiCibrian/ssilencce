/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 */

package com.ssilencce.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ssilencce.core.model.download.DownloadJob
import com.ssilencce.core.model.download.DownloadSource
import com.ssilencce.core.model.download.DownloadStage
import com.ssilencce.core.model.download.DownloadTrackMetadata
import com.ssilencce.core.model.download.LyricsStatus
import com.ssilencce.core.model.download.YtCandidate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Persisted download queue row (run 12, Room v12). Every persisted [DownloadJob]
 * field has a column (the live-derived `waitingReason` is not stored);
 * [metadataJson] holds the serialized [DownloadTrackMetadata] and
 * [candidatesJson] the serialized match candidates shown while the job waits in
 * [DownloadStage.NeedsChoice]. The remaining columns are pipeline-internal
 * persistence (collection display name, retry attempts/backoff) with no
 * counterpart in the shared contract model.
 */
@Entity(tableName = "download_job")
data class DownloadJobEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "metadata_json")
    val metadataJson: String,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "yt_url")
    val ytUrl: String?,
    @ColumnInfo(name = "stage")
    val stage: String,
    @ColumnInfo(name = "progress")
    val progress: Float,
    @ColumnInfo(name = "error")
    val error: String?,
    @ColumnInfo(name = "output_path")
    val outputPath: String?,
    @ColumnInfo(name = "lyrics_status")
    val lyricsStatus: String?,
    @ColumnInfo(name = "collection_id")
    val collectionId: String?,
    @ColumnInfo(name = "collection_name")
    val collectionName: String?,
    @ColumnInfo(name = "create_playlist")
    val createPlaylist: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "candidates_json")
    val candidatesJson: String?,
    @ColumnInfo(name = "attempts")
    val attempts: Int,
    @ColumnInfo(name = "next_attempt_at")
    val nextAttemptAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
) {
    fun toDomain(): DownloadJob =
        DownloadJob(
            id = id,
            metadata = decodeMetadata(metadataJson),
            source = runCatching { DownloadSource.valueOf(source) }.getOrDefault(DownloadSource.Spotify),
            ytUrl = ytUrl,
            stage = runCatching { DownloadStage.valueOf(stage) }.getOrDefault(DownloadStage.Queued),
            progress = progress.coerceIn(0f, 1f),
            error = error,
            outputPath = outputPath,
            lyricsStatus = lyricsStatus?.let { runCatching { LyricsStatus.valueOf(it) }.getOrNull() },
            candidates = candidates(),
            collectionId = collectionId,
            createPlaylist = createPlaylist,
            createdAt = createdAt,
        )

    fun candidates(): List<YtCandidate> =
        candidatesJson?.let { raw ->
            runCatching { downloadJson.decodeFromString<List<YtCandidate>>(raw) }.getOrDefault(emptyList())
        } ?: emptyList()

    companion object {
        /** Shared codec: unknown keys are tolerated so older rows survive field additions. */
        val downloadJson =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }

        fun decodeMetadata(json: String): DownloadTrackMetadata =
            runCatching { downloadJson.decodeFromString<DownloadTrackMetadata>(json) }
                .getOrDefault(DownloadTrackMetadata(title = "Unknown"))

        fun encodeMetadata(metadata: DownloadTrackMetadata): String = downloadJson.encodeToString(metadata)

        fun encodeCandidates(candidates: List<YtCandidate>): String? = candidates.takeIf { it.isNotEmpty() }?.let { downloadJson.encodeToString(ListSerializer(YtCandidate.serializer()), it) }

        fun fromDomain(
            job: DownloadJob,
            collectionName: String? = null,
            candidates: List<YtCandidate> = emptyList(),
            attempts: Int = 0,
            nextAttemptAt: Long = 0L,
            updatedAt: Long = job.createdAt,
        ): DownloadJobEntity =
            DownloadJobEntity(
                id = job.id,
                metadataJson = encodeMetadata(job.metadata),
                source = job.source.name,
                ytUrl = job.ytUrl,
                stage = job.stage.name,
                progress = job.progress.coerceIn(0f, 1f),
                error = job.error,
                outputPath = job.outputPath,
                lyricsStatus = job.lyricsStatus?.name,
                collectionId = job.collectionId,
                collectionName = collectionName,
                createPlaylist = job.createPlaylist,
                createdAt = job.createdAt,
                candidatesJson = encodeCandidates(candidates.ifEmpty { job.candidates }),
                attempts = attempts,
                nextAttemptAt = nextAttemptAt,
                updatedAt = updatedAt,
            )
    }
}
