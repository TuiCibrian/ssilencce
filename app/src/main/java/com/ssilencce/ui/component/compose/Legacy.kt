package com.ssilencce.ui.component.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface

/**
 * Legacy name of the shared View-hosted sheet surface. It now delegates to
 * [AuroraSheetSurface] so every platform BottomSheetDialogFragment uses the same 24 dp top
 * corners, glass colour and border as the Compose [com.ssilencce.ui.component.compose.container.AuroraSheet].
 */
@Composable
fun BottomSheetDialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit),
) {
    AuroraSheetSurface(modifier = modifier, content = content)
}
