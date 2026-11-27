package com.ssilencce.ui.adapters.song

import android.content.Context
import android.widget.TextView
import androidx.core.view.isVisible
import com.ssilencce.core.model.list.SongListInfoPolicy
import com.ssilencce.core.sort.SongPlayStatisticsCache
import com.ssilencce.data.model.Song
import com.ssilencce.util.Preferences

/**
 * Shared binder for the optional extra-info line available on song row layouts.
 *
 * Play statistics are read from the already-loaded snapshot and refreshed in the background; the
 * binder never queries the database on the main thread.
 */
object SongListInfoBinder {
    fun bind(
        view: TextView?,
        context: Context,
        song: Song?,
    ) {
        if (view == null) return
        val fields = Preferences.songListInfoFields
        if (song == null || fields.isEmpty()) {
            view.isVisible = false
            return
        }
        val statistics =
            if (SongListInfoPolicy.needsPlayStatistics(fields)) {
                SongPlayStatisticsCache.ensureLoaded()
                SongPlayStatisticsCache.snapshotOrEmpty()[song.id]
            } else {
                null
            }
        val text =
            SongListInfoPolicy.format(
                context = context,
                song = song,
                fields = fields,
                playCount = statistics?.playCount,
                lastPlayedAt = statistics?.timePlayed,
            )
        view.text = text
        view.isVisible = !text.isNullOrBlank()
    }
}
