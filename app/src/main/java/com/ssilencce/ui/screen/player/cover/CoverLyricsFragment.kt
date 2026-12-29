package com.ssilencce.ui.screen.player.cover

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.ssilencce.R
import com.ssilencce.ui.component.base.goToDestination
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.lyrics.CoverLyricsScreen
import com.ssilencce.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ssilencce.ui.screen.lyrics.LyricsViewModel
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.SsilencceTheme
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class CoverLyricsFragment : Fragment() {
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val playerViewModel: PlayerViewModel by activityViewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed,
            )
            setContent {
                SsilencceTheme {
                    CoverLyricsScreen(
                        lyricsViewModel,
                        playerViewModel,
                        onEditClick = { currentSong ->
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs
                                    .Builder(currentSong)
                                    .build()
                                    .toBundle(),
                            )
                        },
                        onSyncClick = { currentSong ->
                            goToDestination(
                                requireActivity(),
                                R.id.nav_lyrics_editor,
                                LyricsEditorFragmentArgs
                                    .Builder(currentSong)
                                    .setStartInSync(true)
                                    .build()
                                    .toBundle(),
                            )
                        },
                        contentVisible = (activity as? MainActivity)?.isAuroraPlayerVisible != false,
                    )
                }
            }
        }
}
