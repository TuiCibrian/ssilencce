package com.ssilencce.extensions.media

import android.content.Context
import com.ssilencce.R
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.data.model.Artist
import com.ssilencce.util.Preferences
import com.ssilencce.util.TagWebsiteFilter
import org.koin.core.context.GlobalContext
import java.util.regex.Pattern

/**
 * A pattern that matches any artist name containing some sequences like "feat.", "ft.", "featuring"
 * and/or other special characters like "/" and ";".
 */
private val artistNamePattern = Pattern.compile("(.*)([(?\\s](feat(uring)?|ft|with)\\.? |\\s?[/;,]\\s?|\\s+x\\s+)(.*)")

fun String.extractMainArtistName(): String {
    val matcher = artistNamePattern.matcher(lowercase())
    if (matcher.matches()) {
        val goIndex = matcher.start(2)
        return this.substring(0, goIndex).trim()
    }
    return this
}

fun String.displayArtistName(applyWebsiteFilter: Boolean = true): String {
    val context = GlobalContext.get().get<Context>()
    val resolved =
        when {
            isArtistNameUnknown() -> context.getString(R.string.unknown_artist)
            isVariousArtists() -> context.getString(R.string.various_artists)
            else -> this
        }
    // Display-only: multi-value tags are shown joined with ", " on single-line surfaces.
    val settings = Preferences.tagSplitSettings
    val display =
        if (settings.isEnabled(TagSplitField.Artist) || settings.isEnabled(TagSplitField.AlbumArtist)) {
            TagSplitPolicy.joinedForDisplay(resolved, settings).takeIf { it.isNotEmpty() } ?: resolved
        } else {
            resolved
        }
    return if (applyWebsiteFilter) TagWebsiteFilter.forEverywhere(display) ?: display else display
}

internal fun String?.isVariousArtists(): Boolean {
    if (isNullOrBlank()) {
        return false
    }
    if (this == Artist.VARIOUS_ARTISTS_DISPLAY_NAME) {
        return true
    }
    return false
}

internal fun String?.isArtistNameUnknown(): Boolean =
    if (isNullOrBlank()) {
        false
    } else {
        trim().let { it.equals("unknown", true) || it.equals("<unknown>", true) }
    }
