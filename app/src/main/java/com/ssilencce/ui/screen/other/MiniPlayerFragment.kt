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

package com.ssilencce.ui.screen.other

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.text.style.ForegroundColorSpan
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.doOnAttach
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import coil3.request.Disposable
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import com.ssilencce.R
import com.ssilencce.coil.crispCoverArtwork
import com.ssilencce.coil.songArtworkCacheIdentity
import com.ssilencce.coil.songImage
import com.ssilencce.core.model.player.ProgressState
import com.ssilencce.core.model.theme.NowPlayingButtonStyle
import com.ssilencce.databinding.FragmentMiniPlayerBinding
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.isTablet
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.media.nowPlayingArtistName
import com.ssilencce.extensions.media.nowPlayingTitle
import com.ssilencce.extensions.resources.*
import com.ssilencce.ui.component.base.SkipButtonTouchHandler
import com.ssilencce.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_NEXT
import com.ssilencce.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_PREVIOUS
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.AuroraAccent
import com.ssilencce.ui.theme.applyCoverShape
import com.ssilencce.ui.theme.auroraGlassDrawable
import com.ssilencce.util.ACCENT_COLOR
import com.ssilencce.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.math.abs

class MiniPlayerFragment :
    Fragment(R.layout.fragment_mini_player),
    View.OnClickListener,
    SkipButtonTouchHandler.Callback {
    private val playerViewModel: PlayerViewModel by activityViewModel()

    private var _binding: FragmentMiniPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var primaryColorSpan: ForegroundColorSpan
    private lateinit var secondaryColorSpan: ForegroundColorSpan

    private val buttonStyle: NowPlayingButtonStyle
        get() =
            if (Preferences.adaptiveControls) {
                Preferences.nowPlayingScreen.buttonStyle
            } else {
                NowPlayingButtonStyle.Normal
            }

    private var disposable: Disposable? = null

    private val accentPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ACCENT_COLOR) {
                view?.post { if (_binding != null) applyAuroraAccentProgress() }
            }
        }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMiniPlayerBinding.bind(view)
        if (Preferences.isAuroraAppearance) {
            view.background = auroraGlassDrawable(view)
            view.doOnAttach {
                it.updateLayoutParams<android.view.ViewGroup.MarginLayoutParams> {
                    leftMargin = 12.dp(it.context)
                    rightMargin = 12.dp(it.context)
                    topMargin = 6.dp(it.context)
                    height = resources.getDimensionPixelSize(R.dimen.mini_player_height) - 12.dp(it.context)
                }
            }
            binding.image.updateLayoutParams<ConstraintLayout.LayoutParams> {
                width = 42.dp(requireContext())
                height = 42.dp(requireContext())
                marginStart = 8.dp(requireContext())
            }
            binding.songTitle.textSize = 13.5f
        }
        binding.progressBar.installWavyAnimatorCleanup()
        applyAuroraAccentProgress()
        PreferenceManager
            .getDefaultSharedPreferences(requireContext())
            .registerOnSharedPreferenceChangeListener(accentPreferenceListener)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                val artworkSidePx =
                    binding.image.layoutParams
                        ?.width
                        ?.takeIf { it > 0 }
                        ?: 50.dp(requireContext())
                val cacheKey =
                    "miniplayer:bar:$artworkSidePx:${songArtworkCacheIdentity(requireContext(), currentSong)}"
                disposable =
                    binding.image.songImage(currentSong) {
                        crispCoverArtwork()
                        size(Size(artworkSidePx, artworkSidePx))
                        precision(Precision.EXACT)
                        scale(Scale.FILL)
                        memoryCacheKey(cacheKey)
                    }
                binding.songTitle.isSelected = true
                binding.songTitle.text = currentSong.nowPlayingTitle()
                binding.songArtist.isSelected = true
                binding.songArtist.text = currentSong.nowPlayingArtistName()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.progressFlow,
                playerViewModel.durationFlow,
            ) { progress, duration -> ProgressState(progress, duration) }
                .filter { progress -> progress.mayUpdateUI }
                .collectLatest {
                    binding.progressBar.max = it.total.toInt()
                    binding.progressBar.setProgressCompat(it.progress.toInt(), true)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                updatePlayPause(isPlaying, buttonStyle)
            }
        }
        primaryColorSpan = textColorPrimary().toForegroundColorSpan()
        secondaryColorSpan = textColorSecondary().toForegroundColorSpan()
        setupImageStyle()
        setUpButtons()
        setUpProgressStyle()
        view.setOnTouchListener { _, event ->
            Preferences.miniPlayerSwipeToSkip && flingPlayBackController.onTouchEvent(event)
        }
    }

    fun setupImageStyle() {
        val cornerRadius = Preferences.getNowPlayingImageCornerRadius(requireContext())
        binding.image.applyCoverShape(Preferences.coverShape, (cornerRadius / 2).toFloat())
    }

    private fun setUpButtons() {
        setupButtonStyle()
        setupExtraControls()
        binding.actionNext.setOnTouchListener(SkipButtonTouchHandler(DIRECTION_NEXT, this))
        binding.actionPrevious.setOnTouchListener(SkipButtonTouchHandler(DIRECTION_PREVIOUS, this))
        binding.actionPlayPause.setOnClickListener(this)
    }

    fun setUpProgressStyle() {
        val isWavy = playerViewModel.isPlaying && Preferences.squigglySeekBar
        binding.progressBar.setAnimatedWave(isWavy)
        binding.progressBar.setWavy(isWavy)
    }

    private fun applyAuroraAccentProgress() {
        if (!Preferences.isAuroraAppearance) return
        val color = AuroraAccent.palette(Preferences.accentColor)?.primaryArgb ?: Color.WHITE
        binding.progressBar.setIndicatorColor(color)
    }

    fun setupButtonStyle() {
        val buttonStyle = this.buttonStyle
        binding.actionNext.setIconResource(buttonStyle.skipNext)
        binding.actionPrevious.setIconResource(buttonStyle.skipPrevious)
        updatePlayPause(playerViewModel.isPlaying, buttonStyle)
    }

    fun setupExtraControls() {
        if (resources.isTablet) {
            binding.actionNext.show()
            binding.actionPrevious.show()
        } else {
            binding.actionNext.isVisible = Preferences.extraControls
            binding.actionPrevious.isVisible = Preferences.extraControls
        }
    }

    override fun onSkipButtonHold(direction: Int) {
        when (direction) {
            DIRECTION_NEXT -> playerViewModel.seekForward()
            DIRECTION_PREVIOUS -> playerViewModel.seekBack()
        }
    }

    override fun onSkipButtonTap(direction: Int) {
        when (direction) {
            DIRECTION_NEXT -> playerViewModel.seekToNext()
            DIRECTION_PREVIOUS -> playerViewModel.seekToPrevious()
        }
    }

    override fun onClick(view: View) {
        when (view) {
            binding.actionPlayPause -> playerViewModel.togglePlayPause()
        }
    }

    override fun onDestroyView() {
        context?.let {
            PreferenceManager.getDefaultSharedPreferences(it).unregisterOnSharedPreferenceChangeListener(accentPreferenceListener)
        }
        disposable?.dispose()
        super.onDestroyView()
        _binding = null
    }

    private fun updatePlayPause(
        isPlaying: Boolean,
        buttonStyle: NowPlayingButtonStyle,
    ) {
        if (isPlaying) {
            binding.actionPlayPause.setIconResource(buttonStyle.pause)
        } else {
            binding.actionPlayPause.setIconResource(buttonStyle.play)
        }
        setUpProgressStyle()
    }

    private var flingPlayBackController =
        GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float,
                ): Boolean {
                    if (abs(velocityX) > abs(velocityY)) {
                        if (velocityX < 0) {
                            playerViewModel.seekToNext()
                            return true
                        } else if (velocityX > 0) {
                            playerViewModel.seekToPrevious()
                            return true
                        }
                    }
                    return false
                }
            },
        )
}
