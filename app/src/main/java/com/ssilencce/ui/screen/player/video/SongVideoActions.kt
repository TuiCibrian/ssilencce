package com.ssilencce.ui.screen.player.video

import android.app.Activity
import android.content.Context
import android.view.Menu
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.core.model.video.SongVideoConfig
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.base.AbsPlayerFragment
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shared entry points for the song/Now Playing overflow actions. */
object SongVideoActions {
    /** Shows the song-video visibility/adjust actions only when [songId] has a stored clip. */
    fun prepareSongMenu(
        menu: Menu,
        context: Context,
        songId: Long,
    ) {
        val hasVideo = songId > 0L && SongVideoStore.hasVideo(context, songId)
        menu.findItem(R.id.action_remove_song_video)?.isVisible = hasVideo
        menu.findItem(R.id.action_song_video_visibility)?.apply {
            isVisible = hasVideo
            if (hasVideo && SongVideoStore.isConfigLoaded()) {
                setTitle(
                    if (SongVideoStore.config(context, songId).showVideo) {
                        R.string.action_song_video_show_cover
                    } else {
                        R.string.action_song_video_show_video
                    },
                )
            }
        }
        menu.findItem(R.id.action_song_video_adjust)?.isVisible = hasVideo
    }

    fun pick(
        fragment: Fragment,
        song: Song,
    ) {
        if (song.id <= 0L) return
        fragment.startActivity(SongVideoPickerActivity.intent(fragment.requireContext(), song.id))
    }

    fun remove(
        fragment: Fragment,
        song: Song,
    ) {
        if (song.id <= 0L) return
        val context = fragment.requireContext()
        val appContext = context.applicationContext
        if (!SongVideoStore.hasVideo(appContext, song.id)) {
            context.showToast(R.string.song_video_none)
            return
        }
        fragment.lifecycleScope.launch {
            val removed = withContext(Dispatchers.IO) { SongVideoStore.delete(appContext, song.id) }
            withContext(Dispatchers.Main) {
                context.showToast(if (removed) R.string.song_video_removed else R.string.song_video_remove_failed)
            }
        }
    }

    /** Per-song "Show cover" / "Show video" toggle; the stored clip is kept untouched. */
    fun toggleVisibility(
        fragment: Fragment,
        song: Song,
    ) {
        if (song.id <= 0L) return
        val context = fragment.requireContext()
        val appContext = context.applicationContext
        if (!SongVideoStore.hasVideo(appContext, song.id)) return
        fragment.lifecycleScope.launch {
            val showVideo = !SongVideoStore.configLoaded(appContext, song.id).showVideo
            val saved = SongVideoStore.setShowVideo(appContext, song.id, showVideo)
            if (saved) {
                context.showToast(
                    if (showVideo) R.string.song_video_video_shown else R.string.song_video_cover_shown,
                )
            } else {
                context.showToast(R.string.song_video_settings_failed)
            }
        }
    }

    /** Opens the crop editor for the song's effective display mode (or [mode] when given). */
    fun adjust(
        fragment: Fragment,
        song: Song,
        mode: SongVideoDisplayMode? = null,
    ) {
        if (song.id <= 0L) return
        val context = fragment.requireContext()
        if (!SongVideoStore.hasVideo(context, song.id)) return
        val openEditor: (SongVideoDisplayMode) -> Unit = { targetMode ->
            if (fragment.isAdded) {
                val (width, height) = aspectForFragment(fragment, targetMode)
                fragment.startActivity(
                    SongVideoCropActivity.intent(fragment.requireContext(), song.id, targetMode, width, height),
                )
            }
        }
        if (mode != null) {
            openEditor(mode)
        } else if (SongVideoStore.isConfigLoaded()) {
            openEditor(SongVideoStore.config(context, song.id).effectiveDisplayMode(Preferences.songVideoDisplayMode))
        } else {
            fragment.lifecycleScope.launch {
                val config = SongVideoStore.configLoaded(context.applicationContext, song.id)
                openEditor(config.effectiveDisplayMode(Preferences.songVideoDisplayMode))
            }
        }
    }

    /**
     * Opens the crop editor for [song] when its persisted config resolves to an active Fullscreen
     * background clip under [globalMode]. Awaits the loaded snapshot on IO when warm-up has not
     * published it yet so the decision never uses the cold-start defaults.
     */
    fun openAdjustIfFullscreenActive(
        fragment: Fragment,
        song: Song,
        globalMode: SongVideoDisplayMode,
    ) {
        if (song.id <= 0L) return
        val context = fragment.context ?: return
        val appContext = context.applicationContext
        if (!SongVideoStore.hasVideo(appContext, song.id)) return
        val openIfActive: (SongVideoConfig) -> Unit = { config ->
            if (config.showVideo &&
                config.effectiveDisplayMode(globalMode) == SongVideoDisplayMode.FullscreenBackground &&
                fragment.isAdded
            ) {
                val host = fragment.activity
                if (host != null && !host.isFinishing) {
                    openAdjustForActivity(host, song, globalMode)
                }
            }
        }
        if (SongVideoStore.isConfigLoaded()) {
            openIfActive(SongVideoStore.config(appContext, song.id))
        } else {
            fragment.lifecycleScope.launch {
                openIfActive(SongVideoStore.configLoaded(appContext, song.id))
            }
        }
    }

    /**
     * Cycles the current song's display-mode override: follow global -> Fullscreen background
     * (opens the crop editor) -> In cover -> follow global.
     */
    fun cycleSongDisplayMode(
        fragment: Fragment,
        song: Song,
    ) {
        if (song.id <= 0L) return
        val context = fragment.requireContext()
        if (!SongVideoStore.hasVideo(context, song.id)) return
        val appContext = context.applicationContext
        val host = fragment.activity
        fragment.lifecycleScope.launch {
            val current = SongVideoStore.configLoaded(appContext, song.id).requestedDisplayMode()
            val globalMode = Preferences.songVideoDisplayMode
            val next =
                when (current) {
                    null -> {
                        if (globalMode == SongVideoDisplayMode.FullscreenBackground) {
                            SongVideoDisplayMode.InCover
                        } else {
                            SongVideoDisplayMode.FullscreenBackground
                        }
                    }

                    SongVideoDisplayMode.FullscreenBackground -> {
                        SongVideoDisplayMode.InCover
                    }

                    SongVideoDisplayMode.InCover -> {
                        null
                    }
                }
            val saved = SongVideoStore.setDisplayMode(appContext, song.id, next)
            if (!saved) {
                context.showToast(R.string.song_video_settings_failed)
                return@launch
            }
            if (host != null &&
                !host.isFinishing &&
                next == SongVideoDisplayMode.FullscreenBackground &&
                fragment.isAdded
            ) {
                val (width, height) = aspectForFragment(fragment, next)
                host.startActivity(SongVideoCropActivity.intent(host, song.id, next, width, height))
            }
        }
    }

    /**
     * Opens the crop editor for the current song when its effective mode becomes Fullscreen
     * background (e.g. after changing the global setting in Settings).
     */
    fun openAdjustForActivity(
        activity: Activity,
        song: Song,
        mode: SongVideoDisplayMode,
    ) {
        if (song.id <= 0L) return
        if (!SongVideoStore.hasVideo(activity, song.id)) return
        val (width, height) = aspectForActivity(activity, mode)
        activity.startActivity(SongVideoCropActivity.intent(activity, song.id, mode, width, height))
    }

    private fun aspectForFragment(
        fragment: Fragment,
        mode: SongVideoDisplayMode,
    ): Pair<Int, Int> {
        if (mode == SongVideoDisplayMode.InCover) {
            val coverSize = (fragment as? AbsPlayerFragment)?.currentCoverSizeForVideo()
            if (coverSize != null && coverSize.first > 0 && coverSize.second > 0) return coverSize
            return 1 to 1
        }
        val playerView = (fragment as? AbsPlayerFragment)?.view
        if (playerView != null && playerView.width > 0 && playerView.height > 0) {
            return playerView.width to playerView.height
        }
        fragment.activity?.let { return aspectForActivity(it, mode) }
        val metrics = fragment.resources.displayMetrics
        return metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
    }

    private fun aspectForActivity(
        activity: Activity,
        mode: SongVideoDisplayMode,
    ): Pair<Int, Int> {
        if (mode == SongVideoDisplayMode.FullscreenBackground) {
            val container = activity.findViewById<View?>(R.id.player_container)
            if (container != null && container.width > 0 && container.height > 0) {
                return container.width to container.height
            }
        }
        if (mode == SongVideoDisplayMode.InCover) return 1 to 1
        val metrics = activity.resources.displayMetrics
        return metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
    }
}
