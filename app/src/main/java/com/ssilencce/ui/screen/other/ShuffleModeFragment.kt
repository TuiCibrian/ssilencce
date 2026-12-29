package com.ssilencce.ui.screen.other

import androidx.compose.runtime.Composable
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.screen.player.PlayerViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class ShuffleModeFragment : AuroraSheetDialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    @Composable
    override fun SheetContent() {
        ShuffleModeBottomSheet(playerViewModel = playerViewModel)
    }
}
