package com.ssilencce.data.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.kyant.taglib.AudioProperties
import com.kyant.taglib.Metadata
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import com.ssilencce.data.model.ChannelMode
import org.jaudiotagger.tag.reference.GenreTypes
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

private const val MAX_DECODED_COVER_SIZE = 2048

fun Picture.toBitmap(): Bitmap? = decodeBitmapWithinBounds(data, MAX_DECODED_COVER_SIZE)

private fun decodeBitmapWithinBounds(
    data: ByteArray,
    maxDimension: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= maxDimension ||
        bounds.outHeight / (sampleSize * 2) >= maxDimension
    ) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeByteArray(data, 0, data.size, options)
}

class MetadataReader(
    uri: Uri,
    readPictures: Boolean = false,
) : KoinComponent {
    private var metadata: Metadata? = null
    private var audioProperties: AudioProperties? = null

    private val pictures get() = metadata?.pictures
    private val tags get() = metadata?.propertyMap

    val hasMetadata get() = metadata != null
    val hasPictures get() = pictures?.isNotEmpty() == true

    init {
        try {
            get<ContentResolver>().openFileDescriptor(uri, "r")?.use {
                metadata = TagLib.getMetadata(it.dup().detachFd(), readPictures = readPictures)
                audioProperties = TagLib.getAudioProperties(it.dup().detachFd())
            }
        } catch (t: Throwable) {
            Log.e("MetadataWorker", "Error reading file $uri", t)
        }
    }

    fun bitrate(): String? {
        if (audioProperties == null || audioProperties!!.bitrate <= 0) {
            return null
        }

        return "${audioProperties!!.bitrate} kbps"
    }

    /** Returns the stream length in milliseconds, or null when TagLib cannot determine it. */
    fun durationMs(): Long? = audioProperties?.length?.toLong()?.takeIf { it > 0 }

    fun sampleRateHz(): Int? = audioProperties?.sampleRate?.takeIf { it > 0 }

    fun channelCount(): Int? = audioProperties?.channels?.takeIf { it > 0 }

    fun sampleRate(): String? {
        if (audioProperties == null || audioProperties!!.sampleRate <= 0) {
            return null
        }

        return if (audioProperties!!.sampleRate >= 1000) {
            "%.1f kHz".format(audioProperties!!.sampleRate / 1000.0)
        } else {
            "${audioProperties!!.sampleRate} Hz"
        }
    }

    fun channelMode(): ChannelMode? {
        val channelCount = audioProperties?.channels ?: -1
        if (channelCount < 1) return null
        return ChannelMode.fromChannels(channelCount)
    }

    fun channelName(): String? {
        val mode = channelMode()
        return if (mode != null) {
            get<Context>().getString(mode.labelRes)
        } else {
            null
        }
    }

    /**
     * Returns a map containing all the metadata present in the file.
     *
     * If there is no metadata or if the file read failed, this returns an empty map.
     */
    fun all() = tags ?: emptyMap()

    /**
     * Returns all possible values associated with a particular tag.
     *
     * This takes an array of delimiters as a parameter, which can be used to
     * force multiple values to be read.
     */
    fun all(
        key: String,
        delimiters: Array<String> = DEFAULT_DELIMITERS,
    ): Array<String>? {
        val values = tags?.get(key.uppercase())
        if (values?.size == 1 && delimiters.isNotEmpty()) {
            val single = values.single()
            for (delimiter in delimiters) {
                if (single.contains(delimiter)) {
                    return single.split(delimiter).toTypedArray()
                }
            }
        }
        return values
    }

    fun get(
        key: String,
        index: Int,
        delimiters: Array<String> = DEFAULT_DELIMITERS,
    ) = all(key, delimiters = delimiters)?.getOrNull(index)

    fun first(key: String) = get(key, 0)

    fun value(key: String) = get(key, 0, delimiters = emptyArray())

    fun frontCover() = pictures?.find { it.pictureType == "Front Cover" } ?: pictures?.firstOrNull()

    fun allPictures() = pictures

    fun merge(
        key: String,
        separator: String = "; ",
    ): String? {
        val values = all(key)
        if (values.isNullOrEmpty()) {
            return null
        }
        return if (values.size == 1) {
            values.single()
        } else {
            values.joinToString(separator = separator)
        }
    }

    fun genre() = first(GENRE)?.normalizeGenre()

    fun genres() = all(GENRE)?.map { it.normalizeGenre() }

    private fun String.normalizeGenre(): String {
        val genreAsNumber = toIntOrNull()
        if (genreAsNumber != null) {
            val normalizedGenreName = GenreTypes.getInstanceOf().getValueForId(genreAsNumber)
            if (!normalizedGenreName.isNullOrEmpty()) {
                return normalizedGenreName
            }
        }
        return this
    }

    companion object {
        private val DEFAULT_DELIMITERS = arrayOf("/", ";")

        const val TITLE = "TITLE"
        const val ARTIST = "ARTIST"
        const val ALBUM = "ALBUM"
        const val ALBUM_ARTIST = "ALBUMARTIST"
        const val GENRE = "GENRE"
        const val TRACK_NUMBER = "TRACKNUMBER"
        const val TRACK_TOTAL = "TRACKTOTAL"
        const val DISC_NUMBER = "DISCNUMBER"
        const val DISC_TOTAL = "DISCTOTAL"
        const val YEAR = "DATE"
        const val LYRICS = "LYRICS"
        const val LYRICIST = "LYRICIST"
        const val ARRANGER = "ARRANGER"
        const val COMPOSER = "COMPOSER"
        const val PRODUCER = "PRODUCER"
        const val COMMENT = "COMMENT"
        const val ENCODER = "ENCODER"
        const val COPYRIGHT = "COPYRIGHT"

        /** `TXXX` description holding the lyrics-status marker (run-12 fw2). */
        const val LYRICS_STATUS = "LYRICS_STATUS"
    }
}
