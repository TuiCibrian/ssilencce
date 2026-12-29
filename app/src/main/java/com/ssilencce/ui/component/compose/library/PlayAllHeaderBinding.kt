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

package com.ssilencce.ui.component.compose.library

import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.ssilencce.ui.theme.SsilencceTheme

/**
 * Binds a detail-header [ComposeView] to the fragment's header snapshot. The view only hosts the
 * composition; the owner updates the state when the source count or saved mode changes.
 */
fun ComposeView.bindLibraryPlayAllHeader(
    state: State<LibraryPlayAllHeaderSpec?>,
    modifier: Modifier = Modifier,
) {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        SsilencceTheme {
            state.value?.let { spec ->
                LibraryPlayAllHeader(spec = spec, modifier = modifier)
            }
        }
    }
}
