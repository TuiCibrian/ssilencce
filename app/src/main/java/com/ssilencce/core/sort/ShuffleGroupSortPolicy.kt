package com.ssilencce.core.sort

import com.ssilencce.core.model.shuffle.ShuffleGroupEntity
import com.ssilencce.util.Preferences

/**
 * Resolves the user-configured within-group song order used by Advance Shuffle.
 *
 * The returned mode is a non-persistent [SongSortMode.Dynamic], so it reuses the existing
 * locale-aware collation, ignore-keyword normalization, play statistics cache and descending
 * handling without creating another sort implementation.
 */
object ShuffleGroupSortPolicy {
    fun sortMode(entity: ShuffleGroupEntity): SongSortMode {
        val order = Preferences.shuffleGroupOrder(entity)
        return SongSortMode.Dynamic(order.sortKey, order.descending)
    }
}
