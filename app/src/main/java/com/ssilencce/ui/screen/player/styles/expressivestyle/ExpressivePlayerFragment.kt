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
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.playback.basicPreset
import com.ssilencce.ui.component.base.AbsPlayerControlsFragment
import com.ssilencce.ui.component.base.AbsPlayerFragment
import com.ssilencce.ui.component.preferences.dialog.ExtraInfoPreferenceDialog
import com.ssilencce.ui.screen.player.RepeatOptionsDialog
import com.ssilencce.ui.screen.player.ShuffleModeDialogFragment
import com.ssilencce.ui.screen.player.repeatIconRes
import com.ssilencce.ui.screen.player.repeatLabelRes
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
            combine(
                playerViewModel.repeatSettingsFlow,
                playerViewModel.repeatUiTabFlow,
            ) { _, _ -> Unit }.collect {
                updateRepeatButton()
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
                            when (shuffleState) {
                                ShuffleModeState.Randomize -> R.drawable.ic_randomize_24dp
                                ShuffleModeState.Shuffle -> R.drawable.ic_shuffle_on_24dp
                                ShuffleModeState.Off -> R.drawable.ic_play_in_order_24dp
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
                        contentDescription =
                            context.getString(
                                when {
                                    shuffleState == ShuffleModeState.Randomize -> R.string.randomize_on
                                    shuffleModeEnabled -> R.string.shuffle_on
                                    else -> R.string.shuffle_off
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

    private fun updateRepeatButton() {
        if (_binding == null) return
        val state = playerViewModel.repeatSettings
        val advanced = playerViewModel.repeatUiTab == RepeatUiTab.Advanced
        binding.queueRepeatButton.isVisible = advanced
        binding.repeatButton.apply {
            setIconResource(if (advanced) state.songEnd.repeatIconRes() else state.repeatIconRes())
            applyColor(
                color =
                    if (
                        if (advanced) {
                            state.songEnd != RepeatPolicy.SongEnd.PlayNext
                        } else {
                            RepeatPolicy.isRepeatActive(state)
                        }
                    ) {
                        playerViewModel.colorScheme.primaryColor
                    } else {
                        playerViewModel.colorScheme.secondaryContainerColor
                    },
            )
            contentDescription =
                if (advanced) {
                    context.getString(
                        R.string.repeat_song_end_state,
                        context.getString(state.songEnd.repeatLabelRes()),
                    )
                } else {
                    context.getString(
                        R.string.repeat_options_summary,
                        context.getString(state.songEnd.repeatLabelRes()),
                        context.getString(state.queueEnd.repeatLabelRes()),
                    )
                }
            tooltipText = context.getString(R.string.repeat_options_title)
        }
        binding.queueRepeatButton.apply {
            setIconResource(state.queueEnd.repeatIconRes())
            applyColor(
                color =
                    if (state.queueEnd == RepeatPolicy.QueueEnd.RepeatQueue) {
                        playerViewModel.colorScheme.primaryColor
                    } else {
                        playerViewModel.colorScheme.secondaryContainerColor
                    },
            )
            contentDescription =
                context.getString(
                    R.string.repeat_queue_end_state,
                    context.getString(state.queueEnd.repeatLabelRes()),
                )
            tooltipText = context.getString(R.string.repeat_queue_end_title)
        }
    }

    private fun showRepeatOptions() {
        RepeatOptionsDialog.show(requireActivity().supportFragmentManager)
    }

    private fun setupActions() {
        popupMenu = inflateMenuInView(binding.moreButton)
        binding.songInfo.setOnLongClickListener(this)
        binding.repeatButton.setOnClickListener(this)
        binding.repeatButton.setOnLongClickListener(this)
        binding.queueRepeatButton.setOnClickListener(this)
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
            binding.repeatButton -> showRepeatOptions()
            binding.queueRepeatButton -> showRepeatOptions()
            binding.shuffleButton -> ShuffleModeDialogFragment.show(requireActivity().supportFragmentManager)
        }
    }

    override fun onLongClick(view: View): Boolean {
        if (binding.songInfo == view) {
            ExtraInfoPreferenceDialog
                .nowPlaying(requireContext())
                .show(childFragmentManager, "NOW_PLAYING_EXTRA_INFO")
            return true
        }
        if (binding.repeatButton == view) {
            playerViewModel.cycleRepeatSongEnd()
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
        val repeatState = playerViewModel.repeatSettings
        val songEndActive =
            if (playerViewModel.repeatUiTab == RepeatUiTab.Advanced || repeatState.basicPreset() == null) {
                repeatState.songEnd != RepeatPolicy.SongEnd.PlayNext
            } else {
                RepeatPolicy.isRepeatActive(repeatState)
            }
        val newRepeatColor =
            if (songEndActive) {
                scheme.primaryColor
            } else {
                scheme.secondaryContainerColor
            }
        val oldQueueRepeatColor =
            binding.queueRepeatButton.backgroundTintList?.defaultColor
                ?: oldPrimaryTextColor
        val newQueueRepeatColor =
            if (repeatState.queueEnd == RepeatPolicy.QueueEnd.RepeatQueue) {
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
            binding.queueRepeatButton.tintTarget(oldQueueRepeatColor, newQueueRepeatColor),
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
