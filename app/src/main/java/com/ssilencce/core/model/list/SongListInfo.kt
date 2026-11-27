package com.ssilencce.core.model.list

import android.content.Context
import androidx.annotation.StringRes
import com.ssilencce.R
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.media.asReadableTrackNumber
import com.ssilencce.extensions.media.listDateAdded
import com.ssilencce.extensions.media.listDateModified
import com.ssilencce.extensions.plurals
import com.ssilencce.extensions.utilities.buildInfoString
import com.ssilencce.extensions.utilities.dateStr
import java.util.Locale

/**
 * Optional fields that can be rendered on the dedicated third line of a song row.
 *
 * The enum declaration order is the picker/display order. The default (empty selection) leaves
 * every song row exactly as it was before this option existed.
 */
enum class SongListInfoField(
    @StringRes val labelRes: Int,
) {
    DateModified(R.string.song_info_date_modified),
    DateAdded(R.string.song_info_date_added),
    Duration(R.string.song_info_duration),
    BitrateFormat(R.string.song_info_bitrate_format),
    PlayCount(R.string.song_info_play_count),
    LastPlayed(R.string.song_info_last_played),
    Year(R.string.song_info_year),
    TrackNumber(R.string.song_info_track_number),
    FileName(R.string.song_info_file_name),
    ;

    val needsPlayStatistics: Boolean
        get() = this == PlayCount || this == LastPlayed

    companion object {
        const val MaxFields = 2
    }
}

object SongListInfoPolicy {
    private const val SEPARATOR = ","

    fun decode(raw: String?): List<SongListInfoField> {
        if (raw.isNullOrBlank()) return emptyList()
        val names = raw.split(SEPARATOR).mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()
        return SongListInfoField.entries.filter { it.name in names }.take(SongListInfoField.MaxFields)
    }

    fun encode(fields: Iterable<SongListInfoField>): String =
        fields
            .distinct()
            .take(SongListInfoField.MaxFields)
            .joinToString(SEPARATOR) { it.name }

    fun needsPlayStatistics(fields: List<SongListInfoField>): Boolean = fields.any { it.needsPlayStatistics }

    fun format(
        context: Context,
        song: Song,
        fields: List<SongListInfoField>,
        playCount: Int? = null,
        lastPlayedAt: Long? = null,
    ): String? {
        if (fields.isEmpty()) return null
        val values =
            fields
                .mapNotNull { field ->
                    when (field) {
                        SongListInfoField.DateModified -> {
                            context.getString(R.string.list_date_modified, song.listDateModified(context))
                        }

                        SongListInfoField.DateAdded -> {
                            context.getString(R.string.list_date_added, song.listDateAdded(context))
                        }

                        SongListInfoField.Duration -> {
                            context.getString(R.string.list_duration, song.duration.asReadableDuration())
                        }

                        SongListInfoField.BitrateFormat -> {
                            bitrateAndFormat(context, song)
                        }

                        SongListInfoField.PlayCount -> {
                            playCount?.let { context.plurals(R.plurals.x_plays, it) }
                        }

                        SongListInfoField.LastPlayed -> {
                            lastPlayedAt?.let {
                                context.getString(
                                    R.string.list_last_played,
                                    if (it > 0) context.dateStr(it) else context.getString(R.string.label_never),
                                )
                            }
                        }

                        SongListInfoField.Year -> {
                            song.year.takeIf { it > 0 }?.let { context.getString(R.string.list_year, it) }
                        }

                        SongListInfoField.TrackNumber -> {
                            val trackNumber = song.trackNumber.asReadableTrackNumber()
                            trackNumber.takeIf { it > 0 }?.let {
                                context.getString(R.string.list_track_number, it.toString())
                            }
                        }

                        SongListInfoField.FileName -> {
                            context.getString(R.string.list_file_name, song.fileName)
                        }
                    }
                }.filter { it.isNotBlank() }
        return if (values.isEmpty()) null else values.joinToString(SongListDisplayPolicy.INFO_DELIMITER)
    }

    private fun bitrateAndFormat(
        context: Context,
        song: Song,
    ): String? {
        val fileName = song.data.substringAfterLast('/')
        val format =
            fileName
                .substringAfterLast('.', "")
                .takeIf { it.isNotEmpty() && it.length < fileName.length }
                ?.uppercase(Locale.ROOT)
        val bitrate =
            if (song.size > 0 && song.duration > 0) {
                (song.size * 8 / song.duration).toInt().takeIf { it > 0 }
            } else {
                null
            }
        val bitrateText = bitrate?.let { context.getString(R.string.song_info_kbps, it) }
        return buildInfoString(format, bitrateText)
    }
}
