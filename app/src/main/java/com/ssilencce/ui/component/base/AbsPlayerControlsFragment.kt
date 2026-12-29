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

package com.ssilencce.ui.component.base

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.ViewConfiguration
import android.widget.TextView
import androidx.annotation.CallSuper
import androidx.annotation.LayoutRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.ssilencce.R
import com.ssilencce.core.model.action.NowPlayingAction
import com.ssilencce.core.model.player.PlayerColorScheme
import com.ssilencce.core.model.player.PlayerTintTarget
import com.ssilencce.core.model.player.ProgressState
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.getShapeAppearanceModel
import com.ssilencce.extensions.launchAndRepeatWithViewLifecycle
import com.ssilencce.extensions.media.asReadableDuration
import com.ssilencce.extensions.resources.applyColor
import com.ssilencce.playback.RepeatPolicy
import com.ssilencce.playback.RepeatUiTab
import com.ssilencce.playback.basicPreset
import com.ssilencce.ui.component.preferences.dialog.ExtraInfoPreferenceDialog
import com.ssilencce.ui.component.views.MusicSlider
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.player.PlayerAnimator
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.RepeatOptionsDialog
import com.ssilencce.ui.screen.player.SeekToDialogFragment
import com.ssilencce.ui.screen.player.repeatIconRes
import com.ssilencce.ui.screen.player.repeatLabelRes
import com.ssilencce.util.ANIMATE_PLAYER_CONTROL
import com.ssilencce.util.DISPLAY_ALBUM_TITLE
import com.ssilencce.util.DISPLAY_EXTRA_INFO
import com.ssilencce.util.ENABLE_SCROLLING_TEXT
import com.ssilencce.util.HIDE_WEBSITE_INFO_MODE
import com.ssilencce.util.NOW_PLAYING_EXTRA_INFO
import com.ssilencce.util.PREFER_ALBUM_ARTIST_NAME
import com.ssilencce.util.Preferences
import com.ssilencce.util.SEEK_BAR_TOUCH_ONLY_ON_THUMB
import com.ssilencce.util.SQUIGGLY_SEEK_BAR
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.lang.ref.WeakReference

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsPlayerControlsFragment(
    @LayoutRes layoutRes: Int,
) : Fragment(layoutRes),
    View.OnClickListener,
    View.OnLongClickListener,
    SharedPreferences.OnSharedPreferenceChangeListener,
    SkipButtonTouchHandler.Callback {
    val playerViewModel: PlayerViewModel by activityViewModel()

    protected var playerFragment: AbsPlayerFragment? = null
    private var playerAnimator: PlayerAnimator? = null

    protected open val playPauseFab: FloatingActionButton? = null
    protected open val musicSlider: MusicSlider? = null
    protected open val repeatButton: MaterialButton? = null
    protected open val queueRepeatButton: MaterialButton? = null
    protected open val shuffleButton: MaterialButton? = null
    protected open val songTotalTime: TextView? = null
    protected open val songCurrentProgress: TextView? = null
    protected open val songTitleView: TextView? = null
    protected open val songArtistView: TextView? = null
    protected open val songInfoView: TextView? = null

    protected var isControlAnimationEnabled: Boolean = false
        private set

    protected val isShuffleModeOn: Boolean
        get() = playerViewModel.shuffleModeEnabled

    protected val isRepeatModeOn: Boolean
        get() {
            val state = playerViewModel.repeatSettings
            return if (playerViewModel.repeatUiTab == RepeatUiTab.Advanced || state.basicPreset() == null) {
                state.songEnd != RepeatPolicy.SongEnd.PlayNext
            } else {
                RepeatPolicy.isRepeatActive(state)
            }
        }

    protected val isQueueRepeatModeOn: Boolean
        get() = playerViewModel.repeatSettings.queueEnd == RepeatPolicy.QueueEnd.RepeatQueue

    private var lastPlaybackControlsColor: Int = 0
    private var lastDisabledPlaybackControlsColor: Int = 0

    private var isShown = false
    private var seekStartProgress = 0L

    override fun onAttach(context: Context) {
        super.onAttach(context)
        playerFragment = parentFragment as? AbsPlayerFragment
            ?: error("${javaClass.name} must be a child of ${AbsPlayerFragment::class.java.name}")
    }

    override fun onDetach() {
        super.onDetach()
        playerFragment = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isControlAnimationEnabled = Preferences.animateControls
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        view.layoutDirection = View.LAYOUT_DIRECTION_LTR
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                lastPlaybackControlsColor = scheme.onSurfaceColor
                lastDisabledPlaybackControlsColor = scheme.onSurfaceVariantColor
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(playerViewModel.currentSongFlow, playerViewModel.nextSongFlow)
                { currentSong, nextSong -> Pair(currentSong, nextSong) }.collect { (current, next) ->
                    onSongInfoChanged(current, next)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.extraInfoFlow.collect { extraInfo ->
                onExtraInfoChanged(extraInfo)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                onUpdatePlayPause(isPlaying)
                musicSlider?.animateSquigglyProgress = isPlaying
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.repeatSettingsFlow,
                playerViewModel.repeatUiTabFlow,
            ) { _, _ -> Unit }.collect {
                onUpdateRepeatMode()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.shuffleModeFlow,
                playerViewModel.shuffleStateFlow,
            ) { enabled, state -> Pair(enabled, state) }.collect { (enabled, state) ->
                onUpdateShuffleMode(enabled, randomize = state == ShuffleModeState.Randomize)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.progressFlow,
                playerViewModel.durationFlow,
            ) { progress, duration -> ProgressState(progress, duration) }
                .filter { progress -> progress.mayUpdateUI }
                .collectLatest { progress ->
                    if (musicSlider?.isTrackingTouch == false) {
                        onUpdateSlider(progress.progress, progress.total)
                    }
                }
        }
        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onStart() {
        super.onStart()
        playerAnimator = onCreatePlayerAnimator()
        repeatButton?.setOnLongClickListener(this)
        queueRepeatButton?.setOnClickListener(this)
        if (Preferences.circularPlayButton) {
            playPauseFab?.shapeAppearanceModel =
                requireContext().getShapeAppearanceModel(
                    com.google.android.material.R.style.ShapeAppearance_Material3_Corner_Large,
                    R.style.CircularShapeAppearance,
                )
        }
        songTotalTime?.setOnClickListener(this)
        songCurrentProgress?.setOnClickListener(this)
        songInfoView?.setOnLongClickListener(this)
        setUpProgressSlider()
    }

    override fun onResume() {
        super.onResume()
        val isShown = (activity as? MainActivity)?.panelState == STATE_EXPANDED
        if (isShown && playerAnimator?.isPrepared == true) {
            onShow()
        } else if (!isShown && playerAnimator?.isPrepared == false) {
            onHide()
        } else {
            onShow()
        }
    }

    override fun onClick(view: View) {
        when (view) {
            songCurrentProgress -> {
                SeekToDialogFragment.show(childFragmentManager)
            }

            songTotalTime -> {
                val preferRemainingTime = Preferences.preferRemainingTime
                Preferences.preferRemainingTime = !preferRemainingTime
            }

            queueRepeatButton -> {
                showRepeatOptions()
            }
        }
    }

    override fun onLongClick(view: View): Boolean {
        if (view.id == R.id.songInfo) {
            ExtraInfoPreferenceDialog
                .nowPlaying(requireContext())
                .show(childFragmentManager, "NOW_PLAYING_EXTRA_INFO")
            return true
        }
        if (view === repeatButton) {
            playerViewModel.cycleRepeatSongEnd()
            return true
        }
        return false
    }

    /** Opens the shared repeat modal; every player style routes its repeat button here. */
    protected fun showRepeatOptions() {
        RepeatOptionsDialog.show(requireActivity().supportFragmentManager)
    }

    override fun onSkipButtonHold(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> playerViewModel.seekForward()
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> playerViewModel.seekBack()
        }
    }

    override fun onSkipButtonTap(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> playerViewModel.seekToNext()
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> playerViewModel.seekToPrevious()
        }
    }

    protected fun getSkipButtonTouchHandler(direction: Int): SkipButtonTouchHandler = SkipButtonTouchHandler(direction, this)

    private fun setUpProgressSlider() {
        musicSlider?.setUseSquiggly(Preferences.squigglySeekBar)
        musicSlider?.touchOnlyOnThumb = Preferences.seekBarTouchOnlyOnThumb
        musicSlider?.setListener(
            object : MusicSlider.Listener {
                override fun onProgressChanged(
                    slider: MusicSlider,
                    progress: Int,
                    fromUser: Boolean,
                ) {
                    if (fromUser) {
                        onUpdateSlider(progress.toLong(), playerViewModel.duration)
                    }
                }

                override fun onStartTrackingTouch(slider: MusicSlider) {
                    seekStartProgress = playerViewModel.progress.coerceAtLeast(0L)
                    playerFragment?.onSeekInteraction(true)
                }

                override fun onStopTrackingTouch(slider: MusicSlider) {
                    playerViewModel.seekTo(slider.value.toLong())
                    playerFragment?.onSeekInteraction(false)
                }

                override fun onSeekCancelled(slider: MusicSlider) {
                    onUpdateSlider(seekStartProgress, playerViewModel.duration)
                    playerFragment?.onSeekInteraction(false)
                }
            },
        )
    }

    private fun onUpdateSlider(
        progress: Long,
        total: Long,
    ) {
        musicSlider?.valueTo = total.toInt()
        musicSlider?.value = progress.toInt()
        songCurrentProgress?.text = progress.asReadableDuration()
        songTotalTime?.text =
            if (Preferences.preferRemainingTime) {
                (total - progress).coerceAtLeast(0L).asReadableDuration()
            } else {
                total.asReadableDuration()
            }
    }

    protected open fun onCreatePlayerAnimator(): PlayerAnimator? = null

    protected abstract fun onSongInfoChanged(
        currentSong: Song,
        nextSong: Song,
    )

    protected abstract fun onExtraInfoChanged(extraInfo: String?)

    protected abstract fun onUpdatePlayPause(isPlaying: Boolean)

    open fun onUpdateRepeatMode() {
        val state = playerViewModel.repeatSettings
        val advanced = playerViewModel.repeatUiTab == RepeatUiTab.Advanced
        queueRepeatButton?.isVisible = advanced
        repeatButton?.let {
            it.setIconResource(if (advanced) state.songEnd.repeatIconRes() else state.repeatIconRes())
            it.applyColor(
                getPlaybackControlsColor(isRepeatModeOn),
                isIconButton = true,
            )
            val context = it.context
            it.contentDescription =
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
            it.tooltipText = context.getString(R.string.repeat_options_title)
        }
        queueRepeatButton?.let {
            it.setIconResource(state.queueEnd.repeatIconRes())
            it.applyColor(
                getPlaybackControlsColor(isQueueRepeatModeOn),
                isIconButton = true,
            )
            val context = it.context
            it.contentDescription =
                context.getString(
                    R.string.repeat_queue_end_state,
                    context.getString(state.queueEnd.repeatLabelRes()),
                )
            it.tooltipText = context.getString(R.string.repeat_queue_end_title)
        }
    }

    open fun onUpdateShuffleMode(
        shuffleModeEnabled: Boolean,
        randomize: Boolean = false,
    ) {
        shuffleButton?.let {
            it.setIconResource(
                when {
                    randomize -> R.drawable.ic_randomize_24dp
                    shuffleModeEnabled -> R.drawable.ic_shuffle_on_24dp
                    else -> R.drawable.ic_play_in_order_24dp
                },
            )
            it.applyColor(
                getPlaybackControlsColor(shuffleModeEnabled),
                isIconButton = true,
            )
            it.contentDescription =
                it.context.getString(
                    when {
                        randomize -> R.string.randomize_on
                        shuffleModeEnabled -> R.string.shuffle_on
                        else -> R.string.shuffle_off
                    },
                )
        }
    }

    fun setMarquee(
        vararg textView: TextView?,
        marquee: Boolean,
    ) {
        if (isShown) {
            playerFragment?.setMarquee(textView = textView, marquee = marquee)
        }
    }

    /**
     * Called to notify that the player has been expanded.
     */
    internal open fun onShow() {
        isShown = true
        playerAnimator?.start()
        setMarquee(songTitleView, songArtistView, songInfoView, marquee = true)
    }

    /**
     * Called to notify that the player has been collapsed.
     */
    internal open fun onHide() {
        playerAnimator?.prepare()
        setMarquee(songTitleView, songArtistView, songInfoView, marquee = false)
        isShown = false
    }

    abstract fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget>

    protected fun setViewAction(
        view: View,
        action: NowPlayingAction,
    ) = playerFragment?.setViewAction(view, action)

    protected fun getSongArtist(song: Song) = playerFragment?.getSongArtist(song)

    protected fun getNextSongInfo(nextSong: Song) = playerFragment?.getNextSongInfo(nextSong)

    protected fun isExtraInfoEnabled() = playerFragment?.isExtraInfoEnabled() ?: false

    protected fun getPlaybackControlsColor(
        isEnabled: Boolean,
        controlColor: Int = lastPlaybackControlsColor,
        disabledControlColor: Int = lastDisabledPlaybackControlsColor,
    ) = if (isEnabled) controlColor else disabledControlColor

    @CallSuper
    protected open fun onControlAnimationStateChanged(isEnabled: Boolean) {
        playerAnimator?.isEnabled = isEnabled
    }

    override fun onSharedPreferenceChanged(
        sharedPreferences: SharedPreferences,
        key: String?,
    ) {
        if (view == null) return
        when (key) {
            ANIMATE_PLAYER_CONTROL -> {
                isControlAnimationEnabled = sharedPreferences.getBoolean(key, true)
                onControlAnimationStateChanged(isControlAnimationEnabled)
            }

            SQUIGGLY_SEEK_BAR -> {
                musicSlider?.setUseSquiggly(sharedPreferences.getBoolean(key, false))
                musicSlider?.animateSquigglyProgress = playerViewModel.isPlaying
            }

            SEEK_BAR_TOUCH_ONLY_ON_THUMB -> {
                musicSlider?.touchOnlyOnThumb = sharedPreferences.getBoolean(key, false)
            }

            ENABLE_SCROLLING_TEXT -> {
                val marquee = sharedPreferences.getBoolean(key, false)
                setMarquee(songTitleView, songArtistView, songInfoView, marquee = marquee)
            }

            DISPLAY_ALBUM_TITLE,
            PREFER_ALBUM_ARTIST_NAME,
            HIDE_WEBSITE_INFO_MODE,
            -> {
                onSongInfoChanged(playerViewModel.currentSong, playerViewModel.nextSong)
            }

            DISPLAY_EXTRA_INFO,
            NOW_PLAYING_EXTRA_INFO,
            -> {
                playerViewModel.generateExtraInfo()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }
}

class SkipButtonTouchHandler(
    private val direction: Int,
    private val callback: Callback,
) : OnTouchListener {
    interface Callback {
        fun onSkipButtonHold(direction: Int)

        fun onSkipButtonTap(direction: Int)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isHolding = false
    private var touchedViewRef: WeakReference<View>? = null
    private var touchSlop: Int = -1

    private val repeatRunnable =
        object : Runnable {
            override fun run() {
                val view = touchedViewRef?.get()
                if (view != null && view.isEnabled) {
                    isHolding = true
                    callback.onSkipButtonHold(direction)
                    handler.postDelayed(this, SKIP_TRIGGER_NORMAL_INTERVAL_MILLIS)
                } else {
                    cancel()
                }
            }
        }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(
        view: View,
        event: MotionEvent,
    ): Boolean {
        if (touchSlop < 0) {
            touchSlop = ViewConfiguration.get(view.context).scaledTouchSlop
        }

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchedViewRef = WeakReference(view)
                isHolding = false
                view.isPressed = true
                handler.postDelayed(repeatRunnable, SKIP_TRIGGER_INITIAL_INTERVAL_MILLIS)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isPointInsideView(event.x, event.y, view)) {
                    cancel()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(repeatRunnable)
                val wasPressed = view.isPressed
                view.isPressed = false

                if (event.action == MotionEvent.ACTION_UP && !isHolding && wasPressed) {
                    if (isPointInsideView(event.x, event.y, view)) {
                        callback.onSkipButtonTap(direction)
                    }
                }

                touchedViewRef?.clear()
                touchedViewRef = null
                isHolding = false
                return true
            }
        }
        return false
    }

    private fun isPointInsideView(
        x: Float,
        y: Float,
        view: View,
    ): Boolean =
        x >= -touchSlop && x <= view.width + touchSlop &&
            y >= -touchSlop && y <= view.height + touchSlop

    private fun cancel() {
        handler.removeCallbacks(repeatRunnable)
        touchedViewRef?.get()?.isPressed = false
        touchedViewRef = null
        isHolding = false
    }

    companion object {
        private const val SKIP_TRIGGER_INITIAL_INTERVAL_MILLIS = 1000L
        private const val SKIP_TRIGGER_NORMAL_INTERVAL_MILLIS = 250L

        const val DIRECTION_NEXT = 1
        const val DIRECTION_PREVIOUS = 2
    }
}
