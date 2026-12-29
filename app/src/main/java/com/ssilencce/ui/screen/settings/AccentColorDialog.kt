package com.ssilencce.ui.screen.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences

class AccentColorDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        ColorPickerSheetContent(
            title = stringResource(R.string.accent_color_title),
            description = stringResource(R.string.accent_color_description),
            currentColor = Preferences.accentColor,
            defaultColor = if (Preferences.isAuroraAppearance) AuroraDesign.colors.primary else MaterialTheme.colorScheme.primary,
            defaultLabel = stringResource(R.string.accent_color_default),
            swatchLabelFormat = stringResource(R.string.accent_color_swatch),
            onColorSelected = { color ->
                Preferences.accentColor = color
                dismissAllowingStateLoss()
            },
        )
    }

    companion object {
        const val TAG = "AccentColorDialog"
    }
}
