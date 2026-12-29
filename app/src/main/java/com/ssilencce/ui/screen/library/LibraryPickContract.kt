/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */

package com.ssilencce.ui.screen.library

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.core.os.bundleOf
import com.ssilencce.R

/** Library section a downloads "Browse library" button opens in pick mode. */
enum class DownloadsPickTarget {
    Artist,
    AlbumArtist,
    Album,
    Genre,
}

/**
 * Shared contract for opening an existing library list as a value picker
 * (run-12 fw2): the list keeps its normal scroll/search/sort behaviour, taps
 * toggle selection, and the toolbar confirm action returns the picked names
 * through the fragment result API. Back cancels without setting a result.
 * Normal (non-pick) behaviour is unchanged.
 */
object LibraryPickContract {
    /** Nav argument (boolean, default false): the destination opens in pick mode. */
    const val ARG_PICK_MODE = "downloads_pick_mode"

    /** Nav argument (nullable string): opaque field key echoed back in the result. */
    const val ARG_PICK_CONTEXT = "downloads_pick_context"

    /** Fragment-result request key the caller listens for. */
    const val RESULT_REQUEST_KEY = "downloads_library_pick_result"

    const val RESULT_CONTEXT = "downloads_pick_context"
    const val RESULT_VALUES = "downloads_pick_values"
    const val RESULT_ALBUM_ID = "downloads_pick_album_id"
    const val RESULT_ALBUM_ARTIST = "downloads_pick_album_artist"
    const val RESULT_ALBUM_YEAR = "downloads_pick_album_year"
    const val RESULT_ALBUM_GENRE = "downloads_pick_album_genre"
    const val RESULT_ALBUM_COVER_URI = "downloads_pick_album_cover_uri"

    const val PICK_CONFIRM_ITEM_ID = 0x4C49434B

    /** Adds the always-visible toolbar confirm action used in pick mode. */
    fun Menu.addPickConfirmItem(title: String): MenuItem =
        add(0, PICK_CONFIRM_ITEM_ID, 0, title).apply {
            setIcon(R.drawable.ic_check_24dp)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }

    /** Builds the fragment-result bundle returned on confirm. */
    fun pickResult(
        context: String?,
        values: List<String>,
        albumId: Long = -1L,
        albumArtist: String? = null,
        albumYear: Int = 0,
        albumGenre: String? = null,
        albumCoverUri: String? = null,
    ): Bundle =
        bundleOf(
            RESULT_CONTEXT to context,
            RESULT_VALUES to values.toTypedArray(),
            RESULT_ALBUM_ID to albumId,
            RESULT_ALBUM_ARTIST to albumArtist,
            RESULT_ALBUM_YEAR to albumYear,
            RESULT_ALBUM_GENRE to albumGenre,
            RESULT_ALBUM_COVER_URI to albumCoverUri,
        )
}

/** True when this fragment was navigated to in pick mode. */
fun Bundle?.isPickMode(): Boolean = this?.getBoolean(LibraryPickContract.ARG_PICK_MODE, false) == true

/** The opaque field key this picker was opened for, if any. */
fun Bundle?.pickContext(): String? = this?.getString(LibraryPickContract.ARG_PICK_CONTEXT)
