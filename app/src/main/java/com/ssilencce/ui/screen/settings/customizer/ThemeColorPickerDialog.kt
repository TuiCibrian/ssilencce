package com.ssilencce.ui.screen.settings.customizer

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.ssilencce.R
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.screen.settings.ColorPickerSheetContent

/** HSV picker for one Aurora ribbon color stop; result is delivered with [RESULT_KEY]. */
class ThemeColorPickerDialog : AuroraSheetDialogFragment() {
    @Composable
    override fun SheetContent() {
        val stopIndex = requireArguments().getInt(ARG_STOP_INDEX)
        val initialColor = requireArguments().getInt(ARG_INITIAL_COLOR)
        ColorPickerSheetContent(
            title = stringResource(R.string.ui_customizer_color_stop, stopIndex + 1),
            currentColor = initialColor,
            onColorSelected = { color -> deliver(stopIndex, color) },
        )
    }

    private fun deliver(
        stopIndex: Int,
        color: Int,
    ) {
        parentFragmentManager.setFragmentResult(
            RESULT_KEY,
            bundleOf(ARG_STOP_INDEX to stopIndex, ARG_COLOR to color),
        )
        dismissAllowingStateLoss()
    }

    companion object {
        const val RESULT_KEY = "ui_theme_color_stop"
        const val ARG_STOP_INDEX = "stop_index"
        const val ARG_COLOR = "color"
        private const val ARG_INITIAL_COLOR = "initial_color"
        private const val TAG = "UI_THEME_COLOR_PICKER"

        fun show(
            fragment: Fragment,
            stopIndex: Int,
            initialColor: Int,
        ) {
            ThemeColorPickerDialog()
                .apply {
                    arguments =
                        bundleOf(
                            ARG_STOP_INDEX to stopIndex,
                            ARG_INITIAL_COLOR to initialColor,
                        )
                }.show(fragment.childFragmentManager, TAG)
        }
    }
}
