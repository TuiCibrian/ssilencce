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

package com.ssilencce.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.annotation.WorkerThread
import androidx.documentfile.provider.DocumentFile
import com.ssilencce.util.Preferences

/** A storage tree the user granted through the setup wizard. */
data class SafVolume(
    val uri: String,
    val name: String,
)

/**
 * Persists the SAF tree URIs granted in the setup wizard so SD cards and USB drives stay
 * readable across restarts. The system permission is the source of truth: entries whose
 * permission Android revoked are pruned on the next read.
 */
object SafVolumeAccess {
    private const val TAG = "SafVolumeAccess"

    @WorkerThread
    fun volumes(context: Context): List<SafVolume> {
        val persisted =
            context.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission }
                .map { it.uri.toString() }
                .toSet()
        val stored = Preferences.safVolumeUris
        val available = stored.filter { it in persisted }
        if (available.size != stored.size) {
            Preferences.safVolumeUris = available
        }
        return available.map { uriString ->
            val uri = Uri.parse(uriString)
            SafVolume(uri = uriString, name = displayName(context, uri))
        }
    }

    @WorkerThread
    fun add(
        context: Context,
        uri: Uri,
    ): Boolean {
        val resolver = context.contentResolver
        val read = Intent.FLAG_GRANT_READ_URI_PERMISSION
        val write = Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val granted =
            runCatching { resolver.takePersistableUriPermission(uri, read or write) }.isSuccess ||
                runCatching { resolver.takePersistableUriPermission(uri, read) }.isSuccess
        if (!granted) {
            Log.w(TAG, "The provider did not grant a persisted permission for $uri")
            return false
        }
        val uriString = uri.toString()
        val stored = Preferences.safVolumeUris
        if (uriString !in stored) {
            Preferences.safVolumeUris = stored + uriString
        }
        return true
    }

    @WorkerThread
    fun remove(
        context: Context,
        uriString: String,
    ) {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        runCatching {
            resolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.recoverCatching {
            resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.onFailure { Log.w(TAG, "Could not release the persisted permission for $uri", it) }
        Preferences.safVolumeUris = Preferences.safVolumeUris - uriString
    }

    private fun displayName(
        context: Context,
        uri: Uri,
    ): String {
        val documentName = runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
        if (!documentName.isNullOrBlank()) return documentName
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        return treeId
            ?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast(':')?.takeIf { it.isNotBlank() }
            ?: uri.toString()
    }
}
