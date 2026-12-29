package com.ssilencce.data.local.lyrics

import android.content.Context
import com.ssilencce.data.model.lyrics.LyricsTranslationDocument
import com.ssilencce.data.model.lyrics.LyricsTranslationLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream

/**
 * File-backed translation cache: `files/lyrics_translations/<songId>_<language>.json`.
 * Per-song language choices live beside it in `song_languages.json` so the existing
 * lyrics-translations backup entry carries both. Kept out of Room (run-8 rule).
 */
class LyricsTranslationStore(
    context: Context,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val selectionsMutex = Mutex()

    val directory: File = File(context.filesDir, DIRECTORY_NAME)

    suspend fun load(
        songId: Long,
        language: String,
    ): LyricsTranslationDocument? =
        withContext(Dispatchers.IO) {
            val file = fileFor(songId, language)
            if (!file.isFile || file.length() > MAX_FILE_BYTES) return@withContext null
            runCatching { json.decodeFromString<LyricsTranslationDocument>(file.readText()) }
                .getOrNull()
                ?.takeIf { it.songId == songId }
        }

    /** Writes the document, or removes the file when it contains no translation at all. */
    suspend fun save(document: LyricsTranslationDocument): Boolean =
        withContext(Dispatchers.IO) {
            if (!directory.exists() && !directory.mkdirs()) return@withContext false
            val file = fileFor(document.songId, document.language)
            if (!document.hasTranslations) {
                return@withContext runCatching { !file.exists() || file.delete() }.getOrDefault(false)
            }
            writeJsonFile(file, json.encodeToString(document))
        }

    suspend fun clear(
        songId: Long,
        language: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val file = fileFor(songId, language)
            runCatching { !file.exists() || file.delete() }.getOrDefault(false)
        }

    /** Explicit translation language chosen for [songId], or null to follow the global default. */
    suspend fun selectedLanguage(songId: Long): String? =
        withContext(Dispatchers.IO) {
            if (songId <= 0L) return@withContext null
            selectionsMutex.withLock { readSelectionsLocked()[songId] }
        }

    /** Persists (or clears, when [language] is null) the explicit translation language for [songId]. */
    suspend fun setSelectedLanguage(
        songId: Long,
        language: String?,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (songId <= 0L) return@withContext false
            selectionsMutex.withLock {
                val selections = readSelectionsLocked().toMutableMap()
                if (language == null) {
                    selections.remove(songId)
                } else {
                    selections[songId] = LyricsTranslationLanguages.normalize(language)
                }
                writeSelectionsLocked(selections)
            }
        }

    /** Text files ready to be added to a backup archive. */
    fun backupFiles(): List<File> =
        directory
            .listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()

    /**
     * Restores one archive entry. Only the canonical `<songId>_<language>.json` names and the
     * reserved `song_languages.json` selection map are accepted; documents are re-encoded into
     * their canonical path, so a traversal entry can never be written outside the directory.
     */
    suspend fun restoreFrom(
        fileName: String,
        stream: InputStream,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (fileName == LANGUAGE_SELECTIONS_FILE) {
                return@withContext restoreSelectionsFrom(stream)
            }
            if (!RESTORE_NAME_REGEX.matches(fileName)) return@withContext false
            val document =
                runCatching {
                    json.decodeFromString<LyricsTranslationDocument>(stream.bufferedReader().readText())
                }.getOrNull() ?: return@withContext false
            if (document.songId == 0L || document.language.isBlank() || !document.hasTranslations) {
                return@withContext false
            }
            save(document.copy(language = LyricsTranslationLanguages.normalize(document.language)))
        }

    private suspend fun restoreSelectionsFrom(stream: InputStream): Boolean {
        val incoming =
            runCatching {
                json.decodeFromString<Map<String, String>>(stream.bufferedReader().readText())
            }.getOrNull() ?: return false
        if (incoming.size > MAX_SELECTIONS) return false
        val restored = mutableMapOf<Long, String>()
        for ((key, value) in incoming) {
            val songId = key.toLongOrNull() ?: return false
            if (songId <= 0L || value.isBlank()) return false
            restored[songId] = LyricsTranslationLanguages.normalize(value)
        }
        return selectionsMutex.withLock {
            val merged = readSelectionsLocked().toMutableMap()
            merged.putAll(restored)
            writeSelectionsLocked(merged)
        }
    }

    private fun readSelectionsLocked(): Map<Long, String> {
        val file = File(directory, LANGUAGE_SELECTIONS_FILE)
        if (!file.isFile || file.length() > MAX_FILE_BYTES) return emptyMap()
        val decoded =
            runCatching {
                json.decodeFromString<Map<String, String>>(file.readText())
            }.getOrNull() ?: return emptyMap()
        return buildMap {
            for ((key, value) in decoded) {
                val songId = key.toLongOrNull()
                if (songId != null && songId > 0L && value.isNotBlank()) {
                    put(songId, LyricsTranslationLanguages.normalize(value))
                }
            }
        }
    }

    private fun writeSelectionsLocked(selections: Map<Long, String>): Boolean {
        val file = File(directory, LANGUAGE_SELECTIONS_FILE)
        if (selections.isEmpty()) {
            return runCatching { !file.exists() || file.delete() }.getOrDefault(false)
        }
        if (!directory.exists() && !directory.mkdirs()) return false
        val payload = selections.entries.associate { (songId, language) -> songId.toString() to language }
        return writeJsonFile(file, json.encodeToString(payload))
    }

    private fun writeJsonFile(
        file: File,
        content: String,
    ): Boolean =
        runCatching {
            val temp = File.createTempFile("translation", ".tmp", directory)
            try {
                temp.writeText(content)
                if (!temp.renameTo(file)) {
                    file.writeText(temp.readText())
                    temp.delete()
                }
            } finally {
                if (temp.exists()) temp.delete()
            }
            true
        }.getOrDefault(false)

    fun fileFor(
        songId: Long,
        language: String,
    ): File = File(directory, "${songId}_${safeLanguage(language)}.json")

    private fun safeLanguage(language: String): String =
        LyricsTranslationLanguages
            .normalize(language)
            .replace(UNSAFE_LANGUAGE_CHARS, "")
            .take(MAX_LANGUAGE_LENGTH)
            .ifBlank { "en" }

    companion object {
        const val DIRECTORY_NAME = "lyrics_translations"
        const val LANGUAGE_SELECTIONS_FILE = "song_languages.json"
        const val MAX_FILE_BYTES = 2L * 1024 * 1024

        private const val MAX_SELECTIONS = 50_000
        private const val MAX_LANGUAGE_LENGTH = 16
        private val UNSAFE_LANGUAGE_CHARS = Regex("[^a-z0-9-]")
        private val RESTORE_NAME_REGEX = Regex("^-?[0-9]+_[a-z0-9-]{1,16}\\.json$")
    }
}
