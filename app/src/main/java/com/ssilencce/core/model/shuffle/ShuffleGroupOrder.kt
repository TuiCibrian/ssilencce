package com.ssilencce.core.model.shuffle

import com.ssilencce.core.model.sort.SortKey

/**
 * Selected within-group song order for one [ShuffleGroupEntity].
 *
 * Persisted as a single preference value ("<sortKey>:<asc|desc>") so a list setting can offer
 * both the sorting key and its direction without a second toggle per entity.
 */
data class ShuffleGroupOrder(
    val sortKey: SortKey,
    val descending: Boolean = false,
) {
    companion object {
        private const val SEPARATOR = ":"
        private const val ASCENDING = "asc"
        private const val DESCENDING = "desc"

        fun parse(value: String?): ShuffleGroupOrder? {
            val normalized = value?.trim().orEmpty()
            val separatorIndex = normalized.lastIndexOf(SEPARATOR)
            if (separatorIndex <= 0 || separatorIndex == normalized.lastIndex) return null

            val sortKey = SortKey.entries.firstOrNull { it.value == normalized.substring(0, separatorIndex) } ?: return null
            val descending =
                when (normalized.substring(separatorIndex + 1)) {
                    ASCENDING -> false
                    DESCENDING -> true
                    else -> return null
                }
            return ShuffleGroupOrder(sortKey, descending)
        }
    }
}
