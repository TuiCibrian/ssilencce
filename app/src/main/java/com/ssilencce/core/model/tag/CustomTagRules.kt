package com.ssilencce.core.model.tag

import androidx.annotation.StringRes
import com.ssilencce.R
import java.util.Locale

/** One custom user text tag as exposed by TagLib's property map. */
data class CustomTagValue(
    val name: String,
    val values: List<String>,
)

/** A write operation for a custom tag in the single or batch tag editor. */
sealed interface CustomTagOperation {
    data class Set(
        val value: String,
    ) : CustomTagOperation

    data object Clear : CustomTagOperation
}

enum class CustomTagValidationError(
    @param:StringRes val messageRes: Int,
) {
    NAME_REQUIRED(R.string.custom_tags_name_required),
    NAME_TOO_LONG(R.string.custom_tags_name_too_long),
    NAME_INVALID(R.string.custom_tags_name_invalid),
    NAME_RESERVED(R.string.custom_tags_name_reserved),
    NAME_DUPLICATE(R.string.custom_tags_name_duplicate),
    VALUE_REQUIRED(R.string.custom_tags_value_required),
    VALUE_TOO_LONG(R.string.custom_tags_value_too_long),
}

/**
 * Classification and validation rules for custom user text tags.
 *
 * TagLib flattens ID3v2 `TXXX` descriptions, Vorbis/FLAC comments and MP4
 * freeform atoms into one uppercase property map. Standard schema keys are
 * therefore indistinguishable from custom keys except by name, so the
 * denylist below documents exactly which keys are never treated as custom.
 *
 * The denylist covers:
 * - standard title/artist/album/sort/date/genre/track/disc/credits/URLs
 *   and podcast/iTunes schema keys from TagLib's format mappings;
 * - container/encoder technical fields (major_brand, minor_version,
 *   compatible_brands, encoder/encoding settings, vendor, software);
 * - iTunes normalization/gapless data (ITUNNORM, ITUNSMPB, SMPB, ...);
 * - ReplayGain / R128 gain and peak keys;
 * - MusicBrainz / AcoustID / MusicIP identifiers;
 * - picture/complex keys that are not text properties.
 */
object CustomTagRules {
    const val MAX_NAME_LENGTH = 64
    const val MAX_VALUE_LENGTH = 1024
    const val DISPLAY_VALUE_SEPARATOR = "; "

    private val DENYLIST =
        setOf(
            // Title / artist / album / sort names
            "TITLE",
            "TITLESORT",
            "TITLE_SORT",
            "TITLE SORT",
            "TSOT",
            "ARTIST",
            "ARTISTSORT",
            "ARTIST_SORT",
            "ARTIST SORT",
            "TSOP",
            "ALBUM",
            "ALBUMSORT",
            "ALBUM_SORT",
            "ALBUM SORT",
            "TSOA",
            "ALBUMARTIST",
            "ALBUM_ARTIST",
            "ALBUM ARTIST",
            "ALBUMARTISTSORT",
            "ALBUM_ARTIST_SORT",
            "ALBUM ARTIST SORT",
            "TSO2",
            "COMPOSER",
            "COMPOSERSORT",
            "COMPOSER_SORT",
            "CONDUCTOR",
            "LYRICIST",
            "ORIGINALLYRICIST",
            "ORIGINALARTIST",
            "REMIXER",
            "ARRANGER",
            "PRODUCER",
            "ENGINEER",
            "DJMIXER",
            "MIXER",
            "PERFORMER",
            "AUTHOR",
            "CREATOR",
            // Dates / numbers / genres / media
            "DATE",
            "YEAR",
            "ORIGINALDATE",
            "RELEASEDATE",
            "TAGGINGDATE",
            "ENCODINGTIME",
            "PLAYLISTDELAY",
            "GENRE",
            "MEDIA",
            "SUBTITLE",
            "DISCSUBTITLE",
            "MOOD",
            "BPM",
            "INITIALKEY",
            "KEY",
            "LANGUAGE",
            "ISRC",
            "LENGTH",
            "FILETYPE",
            "TRACKNUMBER",
            "TRACKNUM",
            "TRACKTOTAL",
            "TOTALTRACKS",
            "TRACK",
            "DISCNUMBER",
            "DISC",
            "DISCTOTAL",
            "TOTALDISCS",
            "RATING",
            "COMPILATION",
            "GROUPING",
            "WORK",
            "ORIGINALALBUM",
            "ORIGINALFILENAME",
            // Labels / legal / URLs
            "LABEL",
            "PUBLISHER",
            "ORGANIZATION",
            "COPYRIGHT",
            "PRODUCEDNOTICE",
            "COPYRIGHTURL",
            "FILEWEBPAGE",
            "ARTISTWEBPAGE",
            "AUDIOSOURCEWEBPAGE",
            "RADIOSTATION",
            "RADIOSTATIONOWNER",
            "RADIOSTATIONWEBPAGE",
            "PAYMENTWEBPAGE",
            "PUBLISHERWEBPAGE",
            "OWNER",
            // Text content / user link frames
            "COMMENT",
            "DESCRIPTION",
            "LYRICS",
            "SYNCEDLYRICS",
            "NOTES",
            "URL",
            // Podcast / TV / movement / MP4 standard schema
            "PODCAST",
            "PODCASTCATEGORY",
            "PODCASTDESC",
            "PODCASTID",
            "PODCASTURL",
            "MOVEMENTNAME",
            "MOVEMENTNUMBER",
            "MOVEMENTCOUNT",
            "SHOWWORKMOVEMENT",
            "SHOWSORT",
            "GAPLESSPLAYBACK",
            "TVEPISODE",
            "TVEPISODEID",
            "TVNETWORK",
            "TVSEASON",
            "TVSHOW",
            "SOFTWARE",
            "TOOL",
            "VENDOR",
            // Additional standard identifiers
            "ASIN",
            "BARCODE",
            "CATALOGNUMBER",
            "SCRIPT",
            "LICENSE",
            "RELEASECOUNTRY",
            "RELEASESTATUS",
            "RELEASETYPE",
            "KEYWORDS",
            "ARCHIVELOCATION",
            "CONTACT",
            "LOCATION",
            "VERSION",
            // Encoder / container technical junk
            "MAJOR_BRAND",
            "MINOR_VERSION",
            "COMPATIBLE_BRANDS",
            "ENCODER",
            "ENCODERSETTINGS",
            "ENCODER_SETTINGS",
            "ENCODER_OPTIONS",
            "ENCODER_VERSION",
            "ENCODING_TOOL",
            "ENCODING",
            "ENCODEDBY",
            "ENCODED_BY",
            "TSSE",
            "TENC",
            "ENCODER_TAG",
            // iTunes normalization / gapless
            "ITUNNORM",
            "ITUNSMPB",
            "ITUNPGAP",
            "ITUNES_CDDB_1",
            "CDDB1",
            "SMPB",
            // ReplayGain / R128
            "REPLAYGAIN_TRACK_GAIN",
            "REPLAYGAIN_ALBUM_GAIN",
            "REPLAYGAIN_TRACK_PEAK",
            "REPLAYGAIN_ALBUM_PEAK",
            "REPLAYGAIN_TRACK_MINMAX",
            "REPLAYGAIN_ALBUM_MINMAX",
            "REPLAYGAIN_GAIN",
            "REPLAYGAIN_PEAK",
            "R128_TRACK_GAIN",
            "R128_ALBUM_GAIN",
            // MusicBrainz / AcoustID / MusicIP
            "MUSICBRAINZ_TRACKID",
            "MUSICBRAINZ_ARTISTID",
            "MUSICBRAINZ_ALBUMID",
            "MUSICBRAINZ_ALBUMARTISTID",
            "MUSICBRAINZ_RELEASEGROUPID",
            "MUSICBRAINZ_RELEASETRACKID",
            "MUSICBRAINZ_WORKID",
            "MUSICBRAINZ_ALBUMTYPE",
            "MUSICIP_PUID",
            "ACOUSTID_ID",
            "ACOUSTID_FINGERPRINT",
            // Picture / complex keys
            "PICTURE",
            "COVERART",
            "METADATA_BLOCK_PICTURE",
            "UNKNOWN",
            "TXXX",
            "WXXX",
        )

    private val DENY_PREFIXES =
        listOf(
            "MUSICBRAINZ",
            "ACOUSTID",
            "MUSICIP",
            "REPLAYGAIN",
            "R128_",
            "ITUN",
            "SMPB",
            "UNKNOWN/",
            "WXXX:",
            "COMMENT:",
            "LYRICS:",
            "URL:",
            "PERFORMER:",
        )

    /** Normalizes a property key / tag name to the uppercase form TagLib uses. */
    fun normalizeName(raw: String): String = raw.trim().uppercase(Locale.ROOT)

    /**
     * Returns the custom tag name for a raw TagLib property key, or the
     * normalized key itself when it is already a plain property key.
     */
    fun canonicalName(rawKey: String): String {
        val upper = rawKey.trim().uppercase(Locale.ROOT)
        return when {
            upper.startsWith("TXXX:") -> upper.removePrefix("TXXX:").trim()
            upper.startsWith("----:") -> upper.substringAfterLast(':').trim()
            else -> upper
        }
    }

    /** True when [rawKey] belongs to a custom user text tag rather than a standard/technical field. */
    fun isCustomTagKey(rawKey: String): Boolean {
        val upper = rawKey.trim().uppercase(Locale.ROOT)
        if (upper.isEmpty()) return false
        val name = canonicalName(upper)
        if (name.isEmpty()) return false
        if (name in DENYLIST) return false
        if (DENY_PREFIXES.any { name.startsWith(it) || upper.startsWith(it) }) return false
        if (name.contains("MUSICBRAINZ", ignoreCase = true) || name.contains("ACOUSTID", ignoreCase = true)) return false
        return true
    }

    /** Validates a custom tag name. Returns null when the name is acceptable. */
    fun nameError(rawName: String): CustomTagValidationError? {
        val name = normalizeName(rawName)
        return when {
            name.isEmpty() -> {
                CustomTagValidationError.NAME_REQUIRED
            }

            name.length > MAX_NAME_LENGTH -> {
                CustomTagValidationError.NAME_TOO_LONG
            }

            name.any { char -> char.code !in 0x20..0x7D || char == '=' || char == ':' } -> {
                CustomTagValidationError.NAME_INVALID
            }

            !isCustomTagKey(name) -> {
                CustomTagValidationError.NAME_RESERVED
            }

            else -> {
                null
            }
        }
    }

    /** Validates a non-blank custom tag value. Returns null when the value is acceptable. */
    fun valueError(rawValue: String): CustomTagValidationError? {
        val value = rawValue.trim()
        return when {
            value.isEmpty() -> CustomTagValidationError.VALUE_REQUIRED
            value.length > MAX_VALUE_LENGTH -> CustomTagValidationError.VALUE_TOO_LONG
            else -> null
        }
    }

    fun isUppercase(rawName: String): Boolean = rawName == rawName.uppercase(Locale.ROOT)
}
