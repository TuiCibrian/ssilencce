package com.ssilencce.data.local.tags

import android.content.Context
import android.util.Log
import com.ssilencce.core.model.tag.CustomTagRules
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Collections

private const val EXTRA_TAGS_CACHE_VERSION = 1

@Serializable
data class CachedSongExtraTags(
    val songId: Long,
    val dateModified: Long,
    val size: Long,
    val sortTitle: String? = null,
    val sortArtist: String? = null,
    val sortAlbum: String? = null,
    val sortAlbumArtist: String? = null,
    val customTags: Map<String, List<String>> = emptyMap(),
) {
    fun toSongExtraTags(): SongExtraTags =
        SongExtraTags(
            sortTitle = sortTitle,
            sortArtist = sortArtist,
            sortAlbum = sortAlbum,
            sortAlbumArtist = sortAlbumArtist,
            customTags = customTags,
        )
}

@Serializable
data class ExtraTagsCacheFile(
    val version: Int = EXTRA_TAGS_CACHE_VERSION,
    val entries: List<CachedSongExtraTags> = emptyList(),
)

/**
 * Shared per-song extra-tags index (run-12 fw3).
 *
 * One TagLib read per changed file extracts both the four sort-name tags
 * (`TITLESORT`, `ARTISTSORT`, `ALBUMSORT`, `ALBUMARTISTSORT`) and every
 * custom user text tag (TXXX / Vorbis / MP4 freeform). The compact index is
 * persisted as a small JSON file keyed by song id + date modified + size, so
 * a MediaStore change only re-reads changed, added or removed files. Search
 * and the Tags screen only read the in-memory snapshot; they never open audio
 * files per query. Memory is bounded by capping stored fields per song
 * ([MAX_TAGS_PER_SONG], [MAX_VALUES_PER_TAG], [MAX_VALUE_LENGTH]).
 */
class ExtraTagsIndex(
    context: Context,
    // Resolved only inside refreshWithSongs(): RealSongRepository depends on this index, so an
    // eager Repository dependency here would recreate a Koin instance cycle.
    private val repository: Lazy<Repository>,
) {
    private val cacheFile = File(context.filesDir, CACHE_FILE_NAME)
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
        }
    private val refreshMutex = Mutex()
    private val forcedStaleIds: MutableSet<Long> = Collections.synchronizedSet(HashSet())

    @Volatile
    private var cacheLoaded = false

    @Volatile
    private var currentSnapshot: Snapshot = Snapshot.Empty

    /** Current in-memory snapshot; never reads disk or audio files. */
    fun snapshot(): Snapshot = currentSnapshot

    /** Forces the given songs to be re-read on the next [refresh] even when date/size match. */
    fun invalidateSongs(songIds: Collection<Long>) {
        if (songIds.isEmpty()) return
        synchronized(forcedStaleIds) { forcedStaleIds.addAll(songIds) }
    }

    /** Drops the persisted and in-memory index; the next refresh rebuilds it. */
    fun invalidateAll() {
        refreshMutex.tryLock().let { locked ->
            if (locked) {
                try {
                    runCatching { cacheFile.delete() }
                    currentSnapshot = Snapshot.Empty
                    cacheLoaded = false
                    synchronized(forcedStaleIds) { forcedStaleIds.clear() }
                } finally {
                    refreshMutex.unlock()
                }
            }
        }
    }

    /** Fresh index snapshot plus the library song list loaded for that refresh. */
    class RefreshResult internal constructor(
        val snapshot: Snapshot,
        val songs: List<Song>,
    )

    /**
     * Loads the persisted cache (once) and incrementally refreshes it against
     * the current library off the main thread. Returns the fresh snapshot.
     */
    suspend fun refresh(): Snapshot = refreshWithSongs().snapshot

    /**
     * Same refresh as [refresh], returning the library song list that was already
     * loaded on IO so callers (Tags screen) do not repeat the MediaStore query.
     */
    suspend fun refreshWithSongs(): RefreshResult =
        refreshMutex.withLock {
            withContext(Dispatchers.IO) {
                if (!cacheLoaded) {
                    loadCacheFromDisk()
                }
                val songs = repository.value.allSongs()
                val previous = currentSnapshot.entries
                val stale = synchronized(forcedStaleIds) { forcedStaleIds.toSet() }
                val next = LinkedHashMap<Long, CachedSongExtraTags>(songs.size)
                var changed = previous.size != songs.size
                var index = 0
                for (song in songs) {
                    if (index++ % ACTIVE_CHECK_INTERVAL == 0) {
                        currentCoroutineContext().ensureActive()
                    }
                    val cached = previous[song.id]
                    if (cached != null &&
                        cached.dateModified == song.rawDateModified &&
                        cached.size == song.size &&
                        song.id !in stale
                    ) {
                        next[song.id] = cached
                    } else {
                        next[song.id] = readSong(song)
                        changed = true
                    }
                }
                if (stale.isNotEmpty()) {
                    synchronized(forcedStaleIds) { forcedStaleIds.removeAll(stale) }
                }
                if (changed) {
                    currentSnapshot = buildSnapshot(next)
                    persistCache(next)
                } else if (currentSnapshot.entries !== next && currentSnapshot.entries.keys != next.keys) {
                    currentSnapshot = buildSnapshot(next)
                }
                RefreshResult(currentSnapshot, songs)
            }
        }

    private fun loadCacheFromDisk() {
        cacheLoaded = true
        val entries =
            try {
                if (!cacheFile.exists()) {
                    emptyList()
                } else {
                    val text = cacheFile.readText(Charsets.UTF_8)
                    if (text.isBlank()) {
                        emptyList()
                    } else {
                        val file = json.decodeFromString<ExtraTagsCacheFile>(text)
                        if (file.version == EXTRA_TAGS_CACHE_VERSION) file.entries else emptyList()
                    }
                }
            } catch (throwable: Throwable) {
                Log.w(TAG, "Could not read extra tags cache", throwable)
                emptyList()
            }
        val map = LinkedHashMap<Long, CachedSongExtraTags>(entries.size)
        entries.forEach { entry ->
            if (entry.songId != -1L) map[entry.songId] = entry
        }
        currentSnapshot = buildSnapshot(map)
    }

    private fun readSong(song: Song): CachedSongExtraTags {
        val extra = runCatching { ExtraTagsReader.read(song.uri) }.getOrNull() ?: SongExtraTags()
        return extra.toCacheEntry(song)
    }

    private fun persistCache(entries: Map<Long, CachedSongExtraTags>) {
        try {
            val payload =
                ExtraTagsCacheFile(
                    entries = entries.values.sortedBy { it.songId },
                )
            val text = json.encodeToString(payload)
            val temp = File(cacheFile.parentFile, "$CACHE_FILE_NAME.tmp")
            temp.writeText(text, Charsets.UTF_8)
            if (!temp.renameTo(cacheFile)) {
                cacheFile.delete()
                if (!temp.renameTo(cacheFile)) {
                    temp.copyTo(cacheFile, overwrite = true)
                    temp.delete()
                }
            }
        } catch (throwable: Throwable) {
            Log.w(TAG, "Could not save extra tags cache", throwable)
        }
    }

    private fun buildSnapshot(entries: Map<Long, CachedSongExtraTags>): Snapshot {
        if (entries.isEmpty()) return Snapshot.Empty
        val normalizedSort =
            HashMap<Long, List<String>>()
        entries.forEach { (songId, entry) ->
            val names =
                listOfNotNull(entry.sortTitle, entry.sortArtist, entry.sortAlbum, entry.sortAlbumArtist)
                    .map { ExtraTagsNormalizer.normalize(it) }
                    .filter { it.isNotEmpty() }
                    .distinct()
            if (names.isNotEmpty()) normalizedSort[songId] = names
        }
        return Snapshot(entries.toMap(), normalizedSort)
    }

    private fun SongExtraTags.toCacheEntry(song: Song): CachedSongExtraTags {
        val limitedCustom =
            customTags.entries
                .take(MAX_TAGS_PER_SONG)
                .associate { (name, values) ->
                    name.take(CustomTagRules.MAX_NAME_LENGTH) to
                        values
                            .take(MAX_VALUES_PER_TAG)
                            .map { it.take(MAX_VALUE_LENGTH) }
                            .distinct()
                }
        return CachedSongExtraTags(
            songId = song.id,
            dateModified = song.rawDateModified,
            size = song.size,
            sortTitle = sortTitle?.take(MAX_SORT_FIELD_LENGTH),
            sortArtist = sortArtist?.take(MAX_SORT_FIELD_LENGTH),
            sortAlbum = sortAlbum?.take(MAX_SORT_FIELD_LENGTH),
            sortAlbumArtist = sortAlbumArtist?.take(MAX_SORT_FIELD_LENGTH),
            customTags = limitedCustom,
        )
    }

    class Snapshot internal constructor(
        val entries: Map<Long, CachedSongExtraTags>,
        private val normalizedSortNames: Map<Long, List<String>>,
    ) {
        fun customTags(songId: Long): Map<String, List<String>> = entries[songId]?.customTags.orEmpty()

        fun matchesSortNormalized(
            songId: Long,
            normalizedQuery: String,
        ): Boolean =
            normalizedQuery.isNotEmpty() &&
                normalizedSortNames[songId]?.any { it.contains(normalizedQuery) } == true

        fun matchesSortQuery(
            songId: Long,
            query: String,
        ): Boolean = matchesSortNormalized(songId, ExtraTagsNormalizer.normalize(query))

        /** Song ids whose sort-name tags contain [query] (case/accent-insensitive). */
        fun matchedSongIds(query: String): Set<Long> {
            val normalized = ExtraTagsNormalizer.normalize(query)
            if (normalized.isEmpty()) return emptySet()
            val result = HashSet<Long>()
            normalizedSortNames.forEach { (songId, names) ->
                if (names.any { it.contains(normalized) }) result.add(songId)
            }
            return result
        }

        companion object {
            val Empty = Snapshot(emptyMap(), emptyMap())
        }
    }

    companion object {
        private const val TAG = "ExtraTagsIndex"
        private const val CACHE_FILE_NAME = "extra_tags_index.json"
        private const val ACTIVE_CHECK_INTERVAL = 32
        private const val MAX_TAGS_PER_SONG = 64
        private const val MAX_VALUES_PER_TAG = 16
        private const val MAX_VALUE_LENGTH = 1024
        private const val MAX_SORT_FIELD_LENGTH = 256
    }
}
