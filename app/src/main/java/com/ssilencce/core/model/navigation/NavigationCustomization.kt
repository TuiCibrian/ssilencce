package com.ssilencce.core.model.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ssilencce.R
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.data.download.DownloadsFeature
import org.koin.core.context.GlobalContext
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

private const val LEGACY_LYRICS_STATUS_NAV_KEY = "lyrics_status"
private const val TAGS_NAV_KEY = "tags"

/** Maps the former Lyrics status navigation token to the Tags section. */
fun migrateLegacyNavigationKey(key: String): String = if (key == LEGACY_LYRICS_STATUS_NAV_KEY) TAGS_NAV_KEY else key

/**
 * Number of Aurora ribbon slots shown without scrolling. The trailing "more" entry
 * must always sit within these slots (see [orderedItems]).
 */
const val AURORA_RIBBON_MAX_VISIBLE_SLOTS = 6

/** Key of the Aurora ribbon entry that expands the second (More) navigation row. */
const val AURORA_RIBBON_MORE_KEY = "more"

/**
 * A configurable primary-navigation entry.
 *
 * [key] is persisted instead of destination ids because resource ids are not stable across builds.
 * Library entries carry their [category] so the UI can resolve titles, icons and destinations.
 * Downloads entries are marked [downloadsOnly] so they disappear on builds without the feature
 * (the playstore flavor binds an unavailable `DownloadsFeature`).
 * Opt-in entries ([isDefault] = false) stay in the catalog so the navigation editor can promote
 * them deliberately, but they are part of neither the default state nor the entries appended to
 * older saved states when parsing.
 */
@Immutable
data class NavigationCustomizationItem(
    val key: String,
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val category: CategoryInfo.Category? = null,
    val downloadsOnly: Boolean = false,
    val isDefault: Boolean = true,
) {
    val isAvailable: Boolean
        get() = (category?.isAvailable ?: true) && (!downloadsOnly || downloadsFeatureAvailable())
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
    ): NavigationCustomizationState =
        copy(
            // Enabling an opt-in entry that a saved state never contained must place
            // it in the order, otherwise the persisted token would still omit it.
            order = if (enabled && key !in order) order + key else order,
            hidden = if (enabled) hidden - key else hidden + key,
        )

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

    /**
     * Moves [key] to the slot of [targetKey] in the full persisted order. Unlike [moved],
     * this crosses hidden entries that sit between two visible rows, so drag reordering in
     * the drawer follows the visible row positions exactly.
     */
    fun movedTo(
        key: String,
        targetKey: String,
    ): NavigationCustomizationState {
        if (key == targetKey) return this
        val from = order.indexOf(key)
        val to = order.indexOf(targetKey)
        if (from < 0 || to < 0) return this
        return copy(
            order = order.toMutableList().apply { add(to, removeAt(from)) },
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
                order = group.items.filter { it.isAvailable && it.isDefault }.map { it.key },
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
                    val rawKey = if (isHidden) token.substring(hiddenPrefix.length) else token
                    // Saved drawer states from the former "Lyrics status" section migrate in place.
                    val key = migrateLegacyNavigationKey(rawKey)
                    if (group.itemByKey(key) != null) {
                        if (key !in order) {
                            order += key
                        }
                        if (isHidden) hidden += key
                    }
                }
            // Entries added by a newer app version keep their default (enabled) state. Opt-in
            // entries are not appended: a state saved before they existed must not suddenly
            // show them (the run-12 ribbon downloads entry is opt-in so the default bar
            // keeps its six slots and the trailing "more" entry stays visible).
            group.items.forEach { item ->
                if (item.isAvailable && item.isDefault && item.key !in order) order += item.key
            }
            // "more" is the only way to reach the second row, so the ribbon can never
            // persist it as hidden; the bar must always keep it reachable.
            if (group == NavigationCustomizationGroup.AuroraRibbon) hidden -= AURORA_RIBBON_MORE_KEY
            return NavigationCustomizationState(order, hidden)
        }
    }
}

enum class NavigationCustomizationGroup(
    @param:StringRes val titleRes: Int,
    val preferenceKey: String,
    val items: List<NavigationCustomizationItem>,
    val maxVisible: Int = Int.MAX_VALUE,
    /**
     * Minimum number of visible entries. Zero lets a whole drawer group disappear, which
     * also removes its header from the Aurora drawer.
     */
    val minVisible: Int = 1,
) {
    AuroraRibbon(
        titleRes = R.string.navigation_section_top_bar,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_RIBBON,
        items =
            listOf(
                NavigationCustomizationItem("home", R.string.home_label, R.drawable.icon_home),
                NavigationCustomizationItem("queue", R.string.aurora_queue_label, R.drawable.ic_queue_24dp),
                NavigationCustomizationItem("player", R.string.aurora_player_label, R.drawable.ic_play_24dp),
                NavigationCustomizationItem("folders", R.string.folders_label, R.drawable.icon_folder),
                NavigationCustomizationItem("albums", R.string.albums_label, R.drawable.icon_album),
                // Opt-in: catalogued so the editor can promote it, but not part of the
                // six-entry default bar (its default home is the More row).
                NavigationCustomizationItem(
                    "downloads",
                    R.string.downloads_label,
                    R.drawable.ic_download_24dp,
                    downloadsOnly = true,
                    isDefault = false,
                ),
                NavigationCustomizationItem(AURORA_RIBBON_MORE_KEY, R.string.action_more, R.drawable.ic_more_vert_24dp),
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
                NavigationCustomizationItem("downloads", R.string.downloads_label, R.drawable.ic_download_24dp, downloadsOnly = true),
                NavigationCustomizationItem("settings", R.string.settings_title, R.drawable.ic_settings_24dp),
            ),
    ),
    AuroraDrawerLibrary(
        titleRes = R.string.aurora_drawer_group_library,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY,
        minVisible = 0,
        items =
            listOf(
                navigationCategoryItem(CategoryInfo.Category.Songs),
                navigationCategoryItem(CategoryInfo.Category.Albums),
                navigationCategoryItem(CategoryInfo.Category.Artists),
                navigationCategoryItem(CategoryInfo.Category.AlbumArtists),
                navigationCategoryItem(CategoryInfo.Category.Folders),
                navigationCategoryItem(CategoryInfo.Category.Playlists),
                navigationCategoryItem(CategoryInfo.Category.Genres),
                navigationCategoryItem(CategoryInfo.Category.Years),
                navigationCategoryItem(CategoryInfo.Category.Composers),
                NavigationCustomizationItem("drawer_queue", R.string.aurora_queue_label, R.drawable.ic_queue_24dp),
                navigationCategoryItem(CategoryInfo.Category.Home),
            ),
    ),
    AuroraDrawerDiscover(
        titleRes = R.string.aurora_drawer_group_discover,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_DISCOVER,
        minVisible = 0,
        items =
            listOf(
                NavigationCustomizationItem("search", R.string.search_label, R.drawable.ic_search_24dp),
                NavigationCustomizationItem("most_played", R.string.aurora_most_played, R.drawable.ic_trending_up_24dp),
                NavigationCustomizationItem("recently_added", R.string.aurora_recently_added, R.drawable.ic_library_add_24dp),
                NavigationCustomizationItem("tags", R.string.tags_label, R.drawable.ic_tag_24dp),
                NavigationCustomizationItem("drawer_downloads", R.string.downloads_label, R.drawable.ic_download_24dp, downloadsOnly = true),
            ),
    ),
    AuroraDrawerSystem(
        titleRes = R.string.aurora_drawer_group_system,
        preferenceKey = NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_SYSTEM,
        minVisible = 0,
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
    if (ordered.isEmpty()) {
        // Drawer groups allow every entry to be hidden, which removes the group entirely.
        // The fallback keeps opt-in entries (e.g. ribbon downloads) out of the default bar.
        return if (minVisible == 0) emptyList() else available.filter { it.isDefault }
    }
    if (this != NavigationCustomizationGroup.AuroraRibbon) return ordered
    // The second row is only reachable through "more", so it must stay inside the
    // visible ribbon slots even when a deliberate customization enables more than
    // six entries or orders "more" last. Other entries keep the user's order.
    val more = available.firstOrNull { it.key == AURORA_RIBBON_MORE_KEY } ?: return ordered
    val moreIndex = ordered.indexOf(more)
    if (moreIndex in 0 until AURORA_RIBBON_MAX_VISIBLE_SLOTS) return ordered
    val result = ordered.toMutableList()
    if (moreIndex >= 0) result.removeAt(moreIndex)
    result.add(minOf(AURORA_RIBBON_MAX_VISIBLE_SLOTS - 1, result.size), more)
    return result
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

/** True only on builds whose `DownloadsFeature` binding is available (github/fdroid); safe before Koin starts. */
private fun downloadsFeatureAvailable(): Boolean = runCatching { GlobalContext.getOrNull()?.get<DownloadsFeature>()?.isAvailable }.getOrDefault(false) == true
