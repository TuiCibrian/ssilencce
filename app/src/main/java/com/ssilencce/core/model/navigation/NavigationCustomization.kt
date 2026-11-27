package com.ssilencce.core.model.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ssilencce.R
import com.ssilencce.core.model.CategoryInfo
import java.util.Locale

const val NAVIGATION_CUSTOMIZATION_AURORA_BAR = "navigation_customization_aurora_bar"
const val NAVIGATION_CUSTOMIZATION_AURORA_DRAWER = "navigation_customization_aurora_drawer"
const val NAVIGATION_CUSTOMIZATION_LEGACY_TABS = "navigation_customization_legacy_tabs"

const val NAVIGATION_CUSTOMIZATION_AURORA_RIBBON = "navigation_customization_aurora_ribbon"
const val NAVIGATION_CUSTOMIZATION_AURORA_MORE = "navigation_customization_aurora_more"
const val NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY = "navigation_customization_aurora_drawer_library"
const val NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_DISCOVER = "navigation_customization_aurora_drawer_discover"
const val NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_SYSTEM = "navigation_customization_aurora_drawer_system"

/** Stable preference-style key for a library category in the navigation catalogs. */
fun navigationCategoryKey(category: CategoryInfo.Category): String = "category_" + category.name.lowercase(Locale.ROOT)

/**
 * A configurable primary-navigation entry.
 *
 * [key] is persisted instead of destination ids because resource ids are not stable across builds.
 * Library entries carry their [category] so the UI can resolve titles, icons and destinations.
 */
@Immutable
data class NavigationCustomizationItem(
    val key: String,
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val category: CategoryInfo.Category? = null,
) {
    val isAvailable: Boolean
        get() = category?.isAvailable ?: true
}

/**
 * Persisted order and hidden keys of one navigation section. Unlike the entity-menu state, the
 * hidden entries stay in [order] so their relative position survives being hidden and shown again.
 */
@Immutable
data class NavigationCustomizationState(
    val order: List<String>,
    val hidden: Set<String>,
) {
    fun isEnabled(key: String): Boolean = key !in hidden

    fun withEnabled(
        key: String,
        enabled: Boolean,
    ): NavigationCustomizationState = copy(hidden = if (enabled) hidden - key else hidden + key)

    fun moved(
        key: String,
        offset: Int,
    ): NavigationCustomizationState {
        val index = order.indexOf(key)
        val target = index + offset
        if (index < 0 || target !in order.indices) return this
        return copy(
            order = order.toMutableList().apply { add(target, removeAt(index)) },
        )
    }

    fun toPreference(): String =
        order.joinToString(separator = ",") { key ->
            if (isEnabled(key)) key else hiddenPrefix + key
        }

    companion object {
        private const val hiddenPrefix = "-"

        fun default(group: NavigationCustomizationGroup): NavigationCustomizationState =
            NavigationCustomizationState(
                order = group.items.filter { it.isAvailable }.map { it.key },
                hidden = emptySet(),
            )

        fun fromPreference(
            group: NavigationCustomizationGroup,
            value: String?,
        ): NavigationCustomizationState {
            if (value.isNullOrBlank()) return default(group)
            val order = mutableListOf<String>()
            val hidden = mutableSetOf<String>()
            value
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { token ->
                    val isHidden = token.startsWith(hiddenPrefix)
                    val key = if (isHidden) token.substring(hiddenPrefix.length) else token
                    if (group.itemByKey(key) != null && key !in order) {
                        order += key
                        if (isHidden) hidden += key
                    }
                }
            // Entries added by a newer app version keep their default (enabled) state.
            group.items.forEach { item ->
                if (item.isAvailable && item.key !in order) order += item.key
            }
            return NavigationCustomizationState(order, hidden)
        }
    }
}

enum class NavigationCustomizationGroup(
    @param:StringRes val titleRes: Int,
    val preferenceKey: String,
    val items: List<NavigationCustomizationItem>,
    val maxVisible: Int = Int.MAX_VALUE,
) {
    AuroraRibbon(
        titleRes = R.string.navigation_section_top_bar,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_RIBBON,
        items =
            listOf(
                NavigationCustomizationItem("home", R.string.home_label, R.drawable.icon_home),
                NavigationCustomizationItem("queue", R.string.aurora_queue_label, R.drawable.ic_queue_music_24dp),
                NavigationCustomizationItem("player", R.string.aurora_player_label, R.drawable.ic_play_24dp),
                NavigationCustomizationItem("folders", R.string.folders_label, R.drawable.icon_folder),
                NavigationCustomizationItem("albums", R.string.albums_label, R.drawable.icon_album),
                NavigationCustomizationItem("more", R.string.action_more, R.drawable.ic_more_horiz_24dp),
            ),
    ),
    AuroraMore(
        titleRes = R.string.navigation_section_more,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_MORE,
        items =
            listOf(
                NavigationCustomizationItem("search", R.string.search_label, R.drawable.ic_search_24dp),
                NavigationCustomizationItem("artists", R.string.artists_label, R.drawable.icon_artist),
                NavigationCustomizationItem("playlists", R.string.playlists_label, R.drawable.icon_playlist),
                NavigationCustomizationItem("lyrics", R.string.action_show_lyrics, R.drawable.ic_lyrics_outline_24dp),
                NavigationCustomizationItem("library", R.string.aurora_library_drawer, R.drawable.icon_music),
                NavigationCustomizationItem("settings", R.string.settings_title, R.drawable.ic_settings_24dp),
            ),
    ),
    AuroraDrawerLibrary(
        titleRes = R.string.aurora_drawer_group_library,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY,
        items =
            listOf(
                navigationCategoryItem(CategoryInfo.Category.Songs),
                navigationCategoryItem(CategoryInfo.Category.Albums),
                navigationCategoryItem(CategoryInfo.Category.Artists),
                navigationCategoryItem(CategoryInfo.Category.Folders),
                navigationCategoryItem(CategoryInfo.Category.Playlists),
                navigationCategoryItem(CategoryInfo.Category.Home),
                navigationCategoryItem(CategoryInfo.Category.Genres),
                navigationCategoryItem(CategoryInfo.Category.Years),
                navigationCategoryItem(CategoryInfo.Category.AlbumArtists),
                navigationCategoryItem(CategoryInfo.Category.Composers),
                NavigationCustomizationItem("drawer_queue", R.string.aurora_queue_label, R.drawable.ic_queue_music_24dp),
            ),
    ),
    AuroraDrawerDiscover(
        titleRes = R.string.aurora_drawer_group_discover,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_DISCOVER,
        items =
            listOf(
                NavigationCustomizationItem("most_played", R.string.aurora_most_played, R.drawable.ic_trending_up_24dp),
                NavigationCustomizationItem("recently_added", R.string.aurora_recently_added, R.drawable.ic_history_24dp),
                NavigationCustomizationItem("search", R.string.search_label, R.drawable.ic_search_24dp),
            ),
    ),
    AuroraDrawerSystem(
        titleRes = R.string.aurora_drawer_group_system,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_SYSTEM,
        items =
            listOf(
                NavigationCustomizationItem("equalizer", R.string.equalizer_label, R.drawable.ic_equalizer_24dp),
                NavigationCustomizationItem("settings", R.string.settings_title, R.drawable.ic_settings_24dp),
            ),
    ),
    LegacyTabs(
        titleRes = R.string.library_categories_title,
        preferenceKey = "legacy_navigation_tabs",
        maxVisible = CategoryInfo.MAX_VISIBLE_CATEGORIES,
        items =
            CategoryInfo.Category.entries
                .filter { it.isAvailable }
                .map(::navigationCategoryItem),
    ),
    ;

    fun itemByKey(key: String): NavigationCustomizationItem? = items.firstOrNull { it.key == key }
}

/** Ordered, enabled and currently available entries of [group] for [state]. */
fun NavigationCustomizationGroup.orderedItems(state: NavigationCustomizationState): List<NavigationCustomizationItem> {
    val available = items.filter { it.isAvailable }
    val ordered =
        state.order
            .mapNotNull { key -> available.firstOrNull { it.key == key } }
            .filter { state.isEnabled(it.key) }
    return ordered.ifEmpty { available }
}

enum class NavigationCustomizationPage(
    val preferenceKey: String,
    @param:StringRes val titleRes: Int,
    val groups: List<NavigationCustomizationGroup>,
) {
    AuroraBar(
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_BAR,
        titleRes = R.string.navigation_aurora_bar_title,
        groups = listOf(NavigationCustomizationGroup.AuroraRibbon, NavigationCustomizationGroup.AuroraMore),
    ),
    AuroraDrawer(
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER,
        titleRes = R.string.navigation_aurora_drawer_title,
        groups =
            listOf(
                NavigationCustomizationGroup.AuroraDrawerLibrary,
                NavigationCustomizationGroup.AuroraDrawerDiscover,
                NavigationCustomizationGroup.AuroraDrawerSystem,
            ),
    ),
    Legacy(
        preferenceKey = NAVIGATION_CUSTOMIZATION_LEGACY_TABS,
        titleRes = R.string.navigation_legacy_title,
        groups = listOf(NavigationCustomizationGroup.LegacyTabs),
    ),
    ;

    companion object {
        fun fromPreferenceKey(key: String?): NavigationCustomizationPage? = entries.firstOrNull { it.preferenceKey == key }
    }
}

private fun navigationCategoryItem(category: CategoryInfo.Category): NavigationCustomizationItem =
    NavigationCustomizationItem(
        key = navigationCategoryKey(category),
        titleRes = category.titleRes,
        iconRes = category.iconRes,
        category = category,
    )
