package com.ssilencce.core.sort

import android.icu.text.Collator
import android.icu.text.RuleBasedCollator
import com.ssilencce.util.Preferences
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private data class CollatorKey(
    val locale: Locale,
    val natural: Boolean,
)

private val collators = ConcurrentHashMap<CollatorKey, Collator>()

// Frozen
private fun sortingCollator(
    natural: Boolean,
    locale: Locale,
): Collator =
    collators.computeIfAbsent(CollatorKey(locale, natural)) { key ->
        Collator
            .getInstance(key.locale)
            .apply {
                strength = Collator.PRIMARY
                (this as? RuleBasedCollator)?.numericCollation = key.natural
            }.freeze()
    }

/**
 * Locale-aware collator with numeric collation enabled, used by ordering that is not tied to a
 * configurable tag field (for example folder pickers or tag suggestions).
 */
fun sortingCollator(locale: Locale = Locale.getDefault()): Collator = sortingCollator(natural = true, locale = locale)

/**
 * Collator for [field], honouring the user's per-field natural sorting preference.
 */
fun sortingCollator(
    field: SortField,
    locale: Locale = Locale.getDefault(),
): Collator = sortingCollator(natural = Preferences.isNaturalSortEnabled(field), locale = locale)

fun <T> Iterable<T>.sortedByName(
    field: SortField? = null,
    selector: (T) -> String,
): List<T> {
    val collator = if (field != null) sortingCollator(field) else sortingCollator()
    return sortedWith(compareBy(collator) { selector(it) })
}

fun <T> Iterable<T>.sortedByMediaName(
    field: SortField? = null,
    selector: (T) -> String,
): List<T> {
    val normalizer =
        IgnoreKeywordPolicy.normalizer(
            Preferences.ignoreArticlesWhenSorting,
            Locale.getDefault().language,
            Preferences.sortingIgnoreKeywords,
        )
    return sortedByName(field) { normalizer.normalize(selector(it)) }
}
