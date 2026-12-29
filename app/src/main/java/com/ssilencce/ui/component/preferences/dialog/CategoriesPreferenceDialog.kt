/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.preferences.dialog

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.os.BundleCompat
import com.ssilencce.R
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.util.LIBRARY_CATEGORIES
import com.ssilencce.util.Preferences

/**
 * Library-category editor. Order and visibility are written only when Done is pressed (the old
 * neutral button reset is kept). The checklist is Compose content so it scrolls inside the shared
 * sheet; the earlier embedded RecyclerView lost vertical drags to the sheet gesture in the
 * Compose/View pointer interop.
 */
class CategoriesPreferenceDialog : AuroraSheetDialogFragment() {
    private var latestCategories: List<CategoryInfo> = emptyList()
    private var initialCategories: List<CategoryInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialCategories =
            savedInstanceState
                ?.let { BundleCompat.getParcelableArrayList(it, LIBRARY_CATEGORIES, CategoryInfo::class.java) }
                ?: Preferences.libraryCategories
        latestCategories = initialCategories
    }

    @Composable
    override fun SheetContent() {
        val context = LocalContext.current
        val categories = remember { initialCategories.toMutableStateList() }
        SideEffect { latestCategories = categories.toList() }

        PreferenceSheetScaffold(
            title = stringResource(R.string.library_categories_title),
            onDone = {
                save(categories.toList())
                dismissAllowingStateLoss()
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        categories.clear()
                        categories.addAll(Preferences.getDefaultLibraryCategoryInfos())
                    },
                ) {
                    Text(stringResource(R.string.reset_action))
                }
            }
            categories.forEachIndexed { index, categoryInfo ->
                PreferenceReorderRow(
                    label = stringResource(categoryInfo.category.titleRes),
                    checked = categoryInfo.visible,
                    onCheckedChange = { checked ->
                        val visibleCount = categories.count { it.visible }
                        when {
                            checked && visibleCount >= CategoryInfo.MAX_VISIBLE_CATEGORIES -> {
                                context.showToast(R.string.you_cannot_select_more_than_five_categories)
                            }

                            !checked && visibleCount <= 1 -> {
                                context.showToast(R.string.you_have_to_select_at_least_one_category)
                            }

                            else -> {
                                categories[index] = CategoryInfo(categoryInfo.category, checked)
                            }
                        }
                    },
                    canMoveUp = index > 0,
                    canMoveDown = index < categories.lastIndex,
                    onMoveUp = { categories.add(index - 1, categories.removeAt(index)) },
                    onMoveDown = { categories.add(index + 1, categories.removeAt(index)) },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(LIBRARY_CATEGORIES, ArrayList(latestCategories))
    }

    private fun save(categories: List<CategoryInfo>) {
        if (categories.any { category -> category.visible }) {
            Preferences.libraryCategories = categories
        }
    }
}
