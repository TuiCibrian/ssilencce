package com.ssilencce.coil

import java.security.MessageDigest
import java.util.UUID

/**
 * Bounded, process-local mapping from opaque artwork tokens to library tag values.
 *
 * External clients receive only a process-salted, one-way SHA-256 token in a content URI;
 * album-artist and composer names never appear in the URI, the cache file name or any provider
 * response. The map is intentionally small and process-local: after a restart (or LRU eviction)
 * an unknown token returns no artwork, and Android Auto/AAOS re-browses the library with fresh
 * URIs.
 */
internal object CoverArtTokens {
    enum class Kind {
        ALBUM_ARTIST,
        COMPOSER,
    }

    data class Target(
        val kind: Kind,
        val tag: String,
    )

    private const val MAX_ENTRIES = 16_384
    private const val HEX_DIGITS = "0123456789abcdef"

    // Process-random salt prevents an external app from computing tokens for guessed tag values.
    // Tokens are stable within the process (so repeated reads share a cache entry) but change
    // after a restart together with the in-memory map.
    private val tokenSalt = UUID.randomUUID().toString()

    private val lock = Any()
    private val tokens =
        object : LinkedHashMap<String, Target>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Target>?): Boolean = size > MAX_ENTRIES
        }

    fun tokenFor(
        kind: Kind,
        tag: String,
    ): String {
        val token = sha256Hex("$tokenSalt\u0000${kind.name}\u0000$tag")
        synchronized(lock) {
            tokens[token] = Target(kind, tag)
        }
        return token
    }

    fun targetFor(token: String): Target? = synchronized(lock) { tokens[token] }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                append(HEX_DIGITS[(byte.toInt() shr 4) and 0x0f])
                append(HEX_DIGITS[byte.toInt() and 0x0f])
            }
        }
    }
}
