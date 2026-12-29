package com.ssilencce.ui.screen.sleeptimer

import androidx.compose.runtime.Composable
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import org.koin.androidx.viewmodel.ext.android.viewModel

class SleepTimerFragment : AuroraSheetDialogFragment() {
    private val viewModel: SleepTimerViewModel by viewModel()

    @Composable
    override fun SheetContent() {
        SleepTimerBottomSheet(viewModel = viewModel)
    }
}
