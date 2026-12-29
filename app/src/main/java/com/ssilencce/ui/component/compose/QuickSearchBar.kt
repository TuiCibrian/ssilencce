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

package com.ssilencce.ui.component.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssilencce.R
import com.ssilencce.ui.component.feedback.feedbackBottomChromeAnchor
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

/**
 * Shared search field: a 48 dp fully rounded pill with a leading search glyph and a trailing
 * clear action shown only while the query is non-empty. Aurora gets the glass pill from the
 * run-6 visual contract; the other appearance keeps the same geometry with theme colors.
 */
@Composable
fun QuickSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    anchorBottomChrome: Boolean = false,
) {
    val aurora = Preferences.isAuroraAppearance
    val colors = MaterialTheme.colorScheme
    val containerColor = if (aurora) AuroraDesign.glassStrong else colors.surfaceContainerHigh
    val borderColor = if (aurora) AuroraDesign.border else colors.outlineVariant
    val textColor = if (aurora) AuroraDesign.foreground else colors.onSurface
    val hintColor = if (aurora) AuroraDesign.muted else colors.onSurfaceVariant
    val hint = placeholder ?: stringResource(R.string.quick_search_hint)
    val feedbackAnchor = if (anchorBottomChrome) Modifier.feedbackBottomChromeAnchor() else Modifier

    Surface(
        modifier =
            modifier
                .then(feedbackAnchor)
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = textColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxSize(),
            textStyle = TextStyle(color = textColor, fontSize = 14.sp),
            singleLine = true,
            cursorBrush = SolidColor(textColor),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = hintColor,
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = hint,
                                fontSize = 14.sp,
                                color = hintColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty()) {
                        AuroraIconButton(
                            onClick = { onQueryChange("") },
                            contentDescription = stringResource(R.string.clear_action),
                            iconRes = R.drawable.ic_close_24dp,
                            visualSize = 40.dp,
                            contentColor = hintColor,
                        )
                    }
                }
            },
        )
    }
}
