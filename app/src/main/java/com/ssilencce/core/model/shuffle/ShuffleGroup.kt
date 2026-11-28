package com.ssilencce.core.model.shuffle

import com.ssilencce.data.SongProvider
import com.ssilencce.data.model.Song

/**
 * Minimal [SongProvider] for Advance Shuffle entities that are not library list rows themselves
 * (for example one genre with its songs). Shuffle only needs the songs of each group.
 */
class ShuffleGroup(
    override val songs: List<Song>,
) : SongProvider
