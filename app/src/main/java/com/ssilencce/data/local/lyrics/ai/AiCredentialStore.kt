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

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.ssilencce.util.CryptoUtil

enum class AiCredentialKind(
    val storageKey: String,
) {
    Transcription("transcription"),
    Correction("correction"),
}

/**
 * API keys for the AI lyrics providers.
 *
 * Keys live in their own preferences file (never in an export or backup), are encrypted with
 * [CryptoUtil] (Android Keystore) and are bound to the origin of the base URL they were saved for.
 * A key that cannot be decrypted or is bound to another host counts as not configured. The raw
 * value is only readable through the internal client accessor; public callers get [hasKey],
 * [save] and [clear].
 */
class AiCredentialStore(
    context: Context,
) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)

    /** True when a decryptable key is stored for [baseUrl]'s origin. */
    fun hasKey(
        kind: AiCredentialKind,
        baseUrl: String,
    ): Boolean {
        val origin = AiUrlPolicy.originOf(baseUrl) ?: return false
        return readKeyForOrigin(kind, origin) != null
    }

    /**
     * True when a decryptable key exists for its stored bound host. It does not check the currently
     * configured base URL; use [hasKey] with a base URL to know whether a host is configured.
     */
    fun hasKey(kind: AiCredentialKind): Boolean {
        val origin = preferences.getString(hostKey(kind), null)?.takeIf { it.isNotBlank() } ?: return false
        return origin.isNotEmpty() && readEncryptedKey(kind) != null
    }

    /** Saves [rawKey] for the origin of [baseUrl]; overwrites any previous key for [kind]. */
    fun save(
        kind: AiCredentialKind,
        baseUrl: String,
        rawKey: String,
    ): Boolean {
        val origin = AiUrlPolicy.originOf(baseUrl) ?: return false
        val key = rawKey.trim()
        if (key.isEmpty()) return false
        return try {
            val encrypted = CryptoUtil.encrypt(key)
            preferences.edit(commit = true) {
                putString(keyKey(kind), encrypted)
                putString(hostKey(kind), origin)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun clear(kind: AiCredentialKind): Boolean =
        try {
            preferences.edit(commit = true) {
                remove(keyKey(kind))
                remove(hostKey(kind))
            }
            true
        } catch (_: Throwable) {
            false
        }

    /** Internal raw-key accessor for the AI clients; returns null for host mismatch or bad data. */
    internal fun readKey(
        kind: AiCredentialKind,
        baseUrl: String,
    ): String? {
        val origin = AiUrlPolicy.originOf(baseUrl) ?: return null
        return readKeyForOrigin(kind, origin)
    }

    internal fun readKeyForOrigin(
        kind: AiCredentialKind,
        origin: String,
    ): String? {
        val storedOrigin = preferences.getString(hostKey(kind), null)?.takeIf { it.isNotBlank() } ?: return null
        if (!storedOrigin.equals(origin, ignoreCase = true)) return null
        return readEncryptedKey(kind)
    }

    private fun readEncryptedKey(kind: AiCredentialKind): String? {
        val encrypted = preferences.getString(keyKey(kind), null)?.takeIf { it.isNotBlank() } ?: return null
        return try {
            CryptoUtil.decrypt(encrypted).trim().takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun keyKey(kind: AiCredentialKind): String = "${kind.storageKey}_key"

    private fun hostKey(kind: AiCredentialKind): String = "${kind.storageKey}_host"

    companion object {
        /** SharedPreferences file name (app private, excluded from backups and exports). */
        const val PREFERENCES_FILE = "ai_lyrics_credentials"
    }
}
