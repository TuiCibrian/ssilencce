/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import com.ssilencce.core.model.edits.EditBackground
import com.ssilencce.core.model.edits.EditFormat
import com.ssilencce.core.model.edits.EditTemplate
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.core.model.profile.RecapPageContent
import java.util.UUID

/**
 * Generic image-editor prefill for one recap story page. The edit keeps the page content so the
 * Recap template renders exactly the story design; the editor owns format, caption and export.
 * Shared with the later share-edits merge: `recapPageEdit` is the only recap prefill builder.
 */
fun recapPageEdit(
    page: RecapPageContent,
    id: String = UUID.randomUUID().toString(),
): ImageEdit =
    ImageEdit(
        id = id,
        songId = -1L,
        title = page.headline,
        artist = "",
        durationMs = 0L,
        template = EditTemplate.Recap,
        format = EditFormat.Story,
        background = EditBackground.Solid,
        showTitle = false,
        showArtist = false,
        recapPage = page,
    )
