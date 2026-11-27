package com.ssilencce.ui.screen.player.styles.expressivestyle

import android.animation.AnimatorSet
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.View
import android.widget.ImageView
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.media3.common.Player
import com.ssilencce.R
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.player.PlayerColorSchemeMode
import com.ssilencce.core.model.player.PlayerTintTarget
import com.ssilencce.core.model.player.surfaceTintTarget
import com.ssilencce.core.model.player.tintTarget
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.model.theme.NowPlayingScreen
import com.ssilencce.databinding.FragmentExpressivePlayerBinding
import com.ssilencce.extensions.getOnBackPressedDispatcher
import com.ssilencce.extensions.isLandscape
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.resources.applyColor
import com.ssilencce.extensions.whichFragment
import com.ssilencce.ui.component.base.AbsPlayerControlsFragment
import com.ssilencce.ui.component.base.AbsPlayerFragment
import com.ssilencce.ui.component.preferences.dialog.ExtraInfoPreferenceDialog
import com.ssilencce.util.Preferences
import kotlinx.coroutines.flow.combine

class ExpressivePlayerFragment :
    AbsPlayerFragment(R.layout.fragment_expressive_player),
    View.OnClickListener,
    View.OnLongClickListener {
    private var _binding: FragmentExpressivePlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: ExpressivePlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val playerToolbar: Toolbar?
        get() = binding.playerToolbar

    override val blurView: ImageView
        get() = binding.blur

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Expressive)

    private var popupMenu: PopupMenu? = null
    private var isFavorite = false

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentExpressivePlayerBinding.bind(view)
        setupToolbar()
        setupActions()
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.repeatModeFlow.collect { repeatMode ->
                updateRepeatButton(repeatMode)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.repeatLoadNextPauseFlow.collect {
                updateRepeatButton(playerViewModel.repeatMode)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.shuffleModeFlow,
                playerViewModel.shuffleStateFlow,
            ) { shuffleModeEnabled, shuffleState -> Pair(shuffleModeEnabled, shuffleState) }
                .collect { (shuffleModeEnabled, shuffleState) ->
                    binding.shuffleButton.apply {
                        setIconResource(
                            if (shuffleState == ShuffleModeState.Randomize) {
                                R.drawable.ic_randomize_24dp
                            } else {
                                R.drawable.ic_shuffle_24dp
                            },
                        )
                        applyColor(
                            color =
                                if (shuffleModeEnabled) {
                                    playerViewModel.colorScheme.primaryColor
                                } else {
                                    playerViewModel.colorScheme.secondaryContainerColor
                                },
                        )
                    }
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                _binding?.let { nonNullBinding ->
                    nonNullBinding.title.text = currentSong.nowPlayingTitle()
                    nonNullBinding.text.text = getSongArtist(currentSong)
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.extraInfoFlow.collect { extraInfo ->
                _binding?.let { nonNullBinding ->
                    if (isExtraInfoEnabled()) {
                        nonNullBinding.songInfo.text = extraInfo
                        nonNullBinding.songInfo.isVisible = true
                    } else {
                        nonNullBinding.songInfo.isVisible = false
                    }
                }
            }
        }
        val insetsConsumer = binding.insetsConsumer ?: binding.root
        ViewCompat.setOnApplyWindowInsetsListener(insetsConsumer) { v: View, insets: WindowInsetsCompat ->
            val systemBars = insets.getInsets(Type.systemBars())
            v.updatePadding(top = systemBars.top, bottom = systemBars.bottom)
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun updateRepeatButton(repeatMode: Int) {
        if (_binding == null) return
        binding.repeatButton.apply {
            val loadNextPause = playerViewModel.isRepeatLoadNextPauseActive
            val iconResource =
                when {
                    loadNextPause -> R.drawable.ic_repeat_pause_24dp
                    repeatMode == Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one_24dp
                    else -> R.drawable.ic_repeat_24dp
                }
            setIconResource(iconResource)
            applyColor(
                color =
                    if (repeatMode != Player.REPEAT_MODE_OFF || loadNextPause) {
                        playerViewModel.colorScheme.primaryColor
                    } else {
                        playerViewModel.colorScheme.secondaryContainerColor
                    },
            )
        }
    }

    private fun setupActions() {
        popupMenu = inflateMenuInView(binding.moreButton)
        binding.songInfo.setOnLongClickListener(this)
        binding.repeatButton.setOnClickListener(this)
        binding.shuffleButton.setOnClickListener(this)
        setViewAction(binding.favoriteButton, NowPlayingAction.ToggleFavoriteState)
        setViewAction(binding.openQueueButton, NowPlayingAction.OpenPlayQueue)
        binding.showLyricsButton?.let { setViewAction(it, NowPlayingAction.Lyrics) }
        binding.soundSettingsButton?.let { setViewAction(it, NowPlayingAction.SoundSettings) }
    }

    private fun setupToolbar() {
        playerToolbar?.setNavigationOnClickListener {
            getOnBackPressedDispatcher().onBackPressed()
        }
    }

    override fun onClick(view: View) {
        when (view) {
            binding.repeatButton -> playerViewModel.cycleRepeatMode()
            binding.shuffleButton -> playerViewModel.toggleShuffleMode()
        }
    }

    override fun onLongClick(view: View): Boolean {
        if (binding.songInfo == view) {
            ExtraInfoPreferenceDialog
                .nowPlaying(requireContext())
                .show(childFragmentManager, "NOW_PLAYING_EXTRA_INFO")
            return true
        }
        return false
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.removeItem(R.id.action_favorite)
        menu.removeItem(R.id.action_playing_queue)
        menu.findItem(R.id.action_show_lyrics)?.isVisible = isLandscape()
        menu.findItem(R.id.action_sound_settings)?.isVisible = isLandscape()
    }

    override fun onCreateChildFragments() {
        super.onCreateChildFragments()
        controlsFragment = whichFragment(R.id.playbackControlsFragment)
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor

        val oldTonalColor =
            binding.favoriteButton.backgroundTintList?.defaultColor
                ?: Color.TRANSPARENT

        val oldIconColor =
            binding.openQueueButton.backgroundTintList?.defaultColor
                ?: Color.TRANSPARENT

        val oldRepeatColor =
            binding.repeatButton.backgroundTintList?.defaultColor
                ?: oldPrimaryTextColor
        val newRepeatColor =
            if (playerViewModel.repeatMode != Player.REPEAT_MODE_OFF || playerViewModel.isRepeatLoadNextPauseActive) {
                scheme.primaryColor
            } else {
                scheme.secondaryContainerColor
            }

        val oldShuffleColor =
            binding.shuffleButton.backgroundTintList?.defaultColor
                ?: oldPrimaryTextColor
        val newShuffleColor =
            if (playerViewModel.shuffleModeEnabled) {
                scheme.primaryColor
            } else {
                scheme.secondaryContainerColor
            }
        return listOfNotNull(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
            binding.playerToolbar?.tintTarget(oldIconColor, scheme.onSurfaceColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.onSurfaceColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.onSurfaceVariantColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.onSurfaceVariantColor),
            binding.favoriteButton.tintTarget(oldTonalColor, scheme.secondaryContainerColor),
            binding.moreButton.tintTarget(oldTonalColor, scheme.secondaryContainerColor),
            binding.repeatButton.tintTarget(oldRepeatColor, newRepeatColor),
            binding.shuffleButton.tintTarget(oldShuffleColor, newShuffleColor),
            binding.openQueueButton.tintTarget(oldTonalColor, scheme.secondaryContainerColor),
            binding.showLyricsButton?.tintTarget(oldTonalColor, scheme.secondaryContainerColor),
            binding.soundSettingsButton?.tintTarget(oldTonalColor, scheme.secondaryContainerColor),
        ).toMutableList().also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onIsFavoriteChanged(
        isFavorite: Boolean,
        withAnimation: Boolean,
    ) {
        if (this.isFavorite != isFavorite) {
            this.isFavorite = isFavorite
            binding.favoriteButton.setIsFavorite(isFavorite, withAnimation)
        }
    }

    override fun onLyricsVisibilityChange(
        animatorSet: AnimatorSet,
        lyricsVisible: Boolean,
    ) {
        _binding?.showLyricsButton?.let {
            if (lyricsVisible) {
                it.setIconResource(R.drawable.ic_lyrics_24dp)
                it.contentDescription = getString(R.string.action_hide_lyrics)
            } else {
                it.setIconResource(R.drawable.ic_lyrics_outline_24dp)
                it.contentDescription = getString(R.string.action_show_lyrics)
            }
        }
    }

    override fun onShow() {
        super.onShow()
        setMarquee(binding.title, binding.text, binding.songInfo, marquee = true)
    }

    override fun onHide() {
        super.onHide()
        setMarquee(binding.title, binding.text, binding.songInfo, marquee = false)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
