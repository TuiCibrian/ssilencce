package com.ssilencce.ui.screen.edits

import com.ssilencce.core.model.edits.EditBackground
import com.ssilencce.core.model.edits.EditFormat
import com.ssilencce.core.model.edits.EditTemplate
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.data.model.Song
import java.util.UUID

/**
 * Editor prefills that are not tied to a recap page.
 */
object ImageEditPrefills {
    /**
     * Cover-only Story draft used by the Now Playing "Create cover edit" shortcut. It keeps the
     * song and cover so the editor can still export an image or a 20-second Stories video, but
     * starts without lyric lines or extra text, matching the old cover-only beta share.
     */
    fun coverStory(song: Song): ImageEdit {
        val duration = song.duration.coerceAtLeast(0L)
        return ImageEdit(
            id = UUID.randomUUID().toString(),
            songId = song.id,
            title = song.title,
            artist = song.artistName,
            durationMs = duration,
            template = EditTemplate.CoverLoop,
            format = EditFormat.Story,
            background = EditBackground.CoverBlur,
            showTitle = false,
            showArtist = false,
            lines = emptyList(),
            audioStartMs = 0L,
            audioEndMs = duration,
        )
    }
}
