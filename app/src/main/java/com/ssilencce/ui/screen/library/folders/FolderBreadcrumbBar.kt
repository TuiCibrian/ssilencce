/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.library.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.filesystem.FileSystemQuery
import kotlinx.coroutines.flow.first

/**
 * Horizontal path bar for the hierarchical Folders tab. It shows the ancestors of the level that
 * the screen title names ([currentIsLast] = false), keeps the last crumb visible and scrolls deep
 * paths within the fixed header so they stay readable on narrow screens.
 */
@Composable
fun FolderBreadcrumbBar(
    breadcrumbs: List<FileSystemQuery.Breadcrumb>,
    onCrumbClick: (FileSystemQuery.Breadcrumb) -> Unit,
    modifier: Modifier = Modifier,
    currentIsLast: Boolean = true,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(breadcrumbs) {
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        scrollState.animateScrollTo(scrollState.maxValue)
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        breadcrumbs.forEachIndexed { index, crumb ->
            if (index > 0) {
                Text(
                    text = stringResource(R.string.folder_breadcrumb_separator),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
            val isCurrent = currentIsLast && index == breadcrumbs.lastIndex
            Text(
                text = crumb.name,
                style = MaterialTheme.typography.labelLarge,
                color =
                    if (isCurrent) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (isCurrent) {
                                Modifier
                            } else {
                                Modifier.clickable(role = Role.Button) { onCrumbClick(crumb) }
                            },
                        ).padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
    }
}
