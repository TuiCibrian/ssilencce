package com.ssilencce.ui.screen.player

import android.app.Dialog
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.ui.theme.SsilencceTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Transparent, full-screen host for the Material 3 modal bottom sheet drawn by
 * [BackgroundColorSheet]. The sheet owns the scrim and every dismissal gesture; this host only
 * supplies the activity-scoped view model and clears the live preview when it goes away.
 */
class BackgroundColorDialogFragment : DialogFragment() {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun getTheme(): Int = R.style.Theme_Ssilencce_Dialog_Fullscreen

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        super.onCreateDialog(savedInstanceState).apply {
            // Dismissal belongs to the Material 3 sheet (scrim tap, swipe down or back).
            setCanceledOnTouchOutside(false)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    val song by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    val stored by playerViewModel.songBackgroundColor.collectAsStateWithLifecycle()
                    BackgroundColorSheet(
                        song = song,
                        initialColor = stored?.takeIf { it.songId == song.id }?.color,
                        onPreview = { color ->
                            playerViewModel.previewSongBackgroundColor(song.id, color)
                        },
                        onApply = { color ->
                            playerViewModel.setSongBackgroundColor(song.id, color)
                        },
                        onRestoreDefault = {
                            playerViewModel.setSongBackgroundColor(song.id, null)
                        },
                        onDismiss = { dismissAllowingStateLoss() },
                    )
                }
            }
        }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            // The Material 3 sheet draws its own scrim; do not dim behind the outer host window.
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0f)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        playerViewModel.clearSongBackgroundPreview()
        super.onCancel(dialog)
    }

    override fun onDismiss(dialog: DialogInterface) {
        playerViewModel.clearSongBackgroundPreview()
        super.onDismiss(dialog)
    }

    companion object {
        const val TAG = "BackgroundColorDialog"

        fun newInstance(): BackgroundColorDialogFragment = BackgroundColorDialogFragment()
    }
}
