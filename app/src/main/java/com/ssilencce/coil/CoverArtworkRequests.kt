package com.ssilencce.coil

import android.content.Context
import android.graphics.Bitmap
import androidx.preference.PreferenceManager
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.bitmapConfig
import coil3.request.crossfade
import com.ssilencce.data.model.Song
import com.ssilencce.util.DISABLE_ALBUM_ART
import com.ssilencce.util.GhostMode
import com.ssilencce.util.IGNORE_MEDIA_STORE
import com.ssilencce.util.USE_FOLDER_ART

/**
 * Requests whose artwork side reaches this many pixels (Now Playing, lock-screen cover,
 * notification/async artwork, detail headers and widgets) use the full embedded APIC or the
 * configured folder cover. Smaller list thumbnails keep the faster MediaStore album-art path.
 */
const val HIGH_RES_COVER_REQUEST_PX = 256

/**
 * Shared policy for visible cover surfaces: software ARGB_8888 (no RGB_565 banding), no
 * hardware bitmap, and no crossfade so a previous or placeholder drawable never lingers over a
 * freshly loaded cover.
 */
fun ImageRequest.Builder.crispCoverArtwork(): ImageRequest.Builder =
    crossfade(false)
        .allowHardware(false)
        .allowRgb565(false)
        .bitmapConfig(Bitmap.Config.ARGB_8888)

/**
 * Deterministic Ghost-mode cache generation shared by `CoverProvider`'s disk-cache names and
 * explicit cover memory-cache keys. Enabling Ghost mode or changing the hidden folder set
 * produces a new generation, so previously cached covers are not reused for hidden content.
 */
internal fun ghostArtworkCacheGeneration(): String {
    val enabled = if (GhostMode.isEnabled) "1" else "0"
    val folders = GhostMode.folderPaths.sorted().joinToString("\u0000")
    return "g" + CoverArtTokens.sha256Hex("$enabled\u0000$folders").take(12)
}

/**
 * Artwork + policy identity for explicit cover memory-cache keys. Tag edits, a new embedded or
 * folder cover, changed artwork-source preferences and Ghost-mode changes all invalidate
 * previously cached bitmaps.
 */
fun songArtworkCacheIdentity(
    context: Context,
    song: Song,
): String {
    val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    return buildString {
        append("id=").append(song.id)
        append(":modified=").append(song.rawDateModified)
        append(":album=").append(song.albumId)
        append(":path=").append(song.data)
        append(":folder=").append(preferences.getBoolean(USE_FOLDER_ART, false))
        append(":ignore=").append(preferences.getBoolean(IGNORE_MEDIA_STORE, true))
        append(":art=").append(!preferences.getBoolean(DISABLE_ALBUM_ART, false))
        append(":ghost=").append(ghostArtworkCacheGeneration())
    }
}
