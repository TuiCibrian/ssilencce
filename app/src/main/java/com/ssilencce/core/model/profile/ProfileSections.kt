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

package com.ssilencce.core.model.profile

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ssilencce.R

/**
 * One configurable profile screen section.
 *
 * The ids are persisted instead of resource ids because resource ids are not stable across builds.
 * Sections declared with [implemented] = false are reserved for later profile features: they stay
 * in the persisted order (hidden by default) but are never rendered or offered in the editor.
 */
enum class ProfileSection(
    val key: String,
    @param:StringRes val titleRes: Int,
    val implemented: Boolean,
) {
    Stats("stats", R.string.profile_section_stats, true),
    YearInMusic("year_in_music", R.string.profile_section_year_in_music, true),
    FavoriteLyric("favorite_lyric", R.string.profile_section_favorite_lyric, true),
    Favorites("favorites", R.string.profile_section_favorites, true),
    Achievements("achievements", R.string.profile_section_achievements, true),
    TopLists("top_lists", R.string.profile_section_top_lists, true),
    WhenYouListen("when_you_listen", R.string.profile_section_when_you_listen, true),
    ;

    companion object {
        fun fromKey(key: String): ProfileSection? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Persisted order and hidden state of the profile sections.
 *
 * Hidden sections keep their place in [order], so toggling one back on restores its previous
 * position. Unknown ids are kept in the order as well, which lets sections added by a later
 * update slot in without discarding the user's arrangement.
 */
@Immutable
data class ProfileSectionState(
    val order: List<String>,
    val hidden: Set<String>,
) {
    fun isVisible(section: ProfileSection): Boolean = section.key !in hidden

    fun withVisible(
        section: ProfileSection,
        visible: Boolean,
    ): ProfileSectionState = copy(hidden = if (visible) hidden - section.key else hidden + section.key)

    /**
     * Moves [key] into the slot of [targetKey]. Hidden entries between the two rows move with
     * the list so the visible order follows the drop position exactly.
     */
    fun movedTo(
        key: String,
        targetKey: String,
    ): ProfileSectionState {
        if (key == targetKey) return this
        val from = order.indexOf(key)
        val to = order.indexOf(targetKey)
        if (from < 0 || to < 0) return this
        return copy(order = order.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Implemented sections shown on the profile screen, in persisted order. */
    fun visibleSections(): List<ProfileSection> =
        order
            .mapNotNull(ProfileSection::fromKey)
            .filter { it.implemented && isVisible(it) }

    /** Implemented sections offered by the customize screen, including currently hidden ones. */
    fun customizableSections(): List<ProfileSection> =
        order
            .mapNotNull(ProfileSection::fromKey)
            .filter { it.implemented }

    /**
     * Persists implemented sections (plus any unknown ids from a newer version) in order. Reserved
     * sections are not written, so once a later update implements one it is appended with its new
     * default visibility instead of inheriting the current "hidden until implemented" state.
     */
    fun toPreference(): String =
        order
            .filter { key -> ProfileSection.fromKey(key)?.implemented != false }
            .joinToString(separator = ",") { key ->
                if (key in hidden) hiddenPrefix + key else key
            }

    companion object {
        private const val hiddenPrefix = "-"

        fun default(): ProfileSectionState =
            ProfileSectionState(
                order = ProfileSection.entries.map { it.key },
                hidden =
                    ProfileSection.entries
                        .filterNot { it.implemented }
                        .map { it.key }
                        .toSet(),
            )

        fun fromPreference(value: String?): ProfileSectionState {
            val defaults = default()
            if (value.isNullOrBlank()) return defaults
            val order = mutableListOf<String>()
            val hidden = mutableSetOf<String>()
            value
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { token ->
                    val isHidden = token.startsWith(hiddenPrefix)
                    val key = if (isHidden) token.substring(hiddenPrefix.length) else token
                    if (key.isNotEmpty() && key !in order) {
                        order += key
                        if (isHidden) hidden += key
                    }
                }
            // Sections introduced by a newer version keep their default visibility.
            defaults.order.forEach { key ->
                if (key !in order) {
                    order += key
                    if (key in defaults.hidden) hidden += key
                }
            }
            return ProfileSectionState(order, hidden)
        }
    }
}
