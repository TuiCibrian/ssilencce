package com.ssilencce.core.model.edits

import com.ssilencce.core.model.profile.RecapPageContent
import kotlinx.serialization.Serializable

/** Visual layout of an image edit. */
@Serializable
enum class EditTemplate {
    Card,
    Karaoke,
    CoverLoop,
    Minimal,

    /** A profile recap story page; renders [ImageEdit.recapPage]. */
    Recap,
}

/** Output size of an image edit. The width is always 1080 px. */
@Serializable
enum class EditFormat(
    val width: Int,
    val height: Int,
) {
    Story(1080, 1920),
    Portrait(1080, 1350),
    Square(1080, 1080),
    ;

    val aspectRatio: Float
        get() = width.toFloat() / height
}

/** Background treatment of an image edit. */
@Serializable
enum class EditBackground {
    CoverBlur,
    Palette,
    Solid,
    Gallery,
}

/** Relative text size selected by the user. */
@Serializable
enum class EditTextSize(
    val scale: Float,
) {
    Small(.86f),
    Medium(1f),
    Large(1.18f),
}

/** Horizontal alignment of the editable text. */
@Serializable
enum class EditTextAlignment {
    Start,
    Center,
    End,
}

/**
 * The single serializable model shared by the image editor, its drafts and the future video
 * editor. Image files are referenced by name inside `files/edits/images/` so a draft reopens
 * identically even after the original MediaStore artwork or gallery document is gone.
 */
@Serializable
data class ImageEdit(
    val id: String,
    val songId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long = 0L,
    val template: EditTemplate = EditTemplate.Card,
    val format: EditFormat = EditFormat.Story,
    val background: EditBackground = EditBackground.CoverBlur,
    val backgroundImage: String? = null,
    val coverImage: String? = null,
    /** Full-quality (<=2048 px) cover copy used by exports when the original source is gone. */
    val fullCoverImage: String? = null,
    val paletteColor: Int? = null,
    val showTitle: Boolean = true,
    val showArtist: Boolean = true,
    val caption: String = "",
    val textSize: EditTextSize = EditTextSize.Medium,
    val textAlignment: EditTextAlignment = EditTextAlignment.Center,
    val lines: List<String> = emptyList(),
    val audioStartMs: Long = 0L,
    val audioEndMs: Long = 0L,
    val updatedAt: Long = 0L,
    /** Content of the [EditTemplate.Recap] template; null for song edits. */
    val recapPage: RecapPageContent? = null,
) {
    companion object {
        /** Matches the lyric card limit so every template stays legible. */
        const val MAX_LINES = 6
    }
}
