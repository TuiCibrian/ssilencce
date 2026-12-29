package com.ssilencce.ui.screen.player.video

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.core.model.video.SongVideoDisplayMode
import com.ssilencce.core.model.video.SongVideoTransform
import com.ssilencce.data.local.video.SongVideoStore
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Full-screen Compose crop/scale editor for one song's stored clip. The transform is persisted
 * per song and per display mode next to the clip store only when the user taps Done.
 */
class SongVideoCropActivity : ComponentActivity() {
    private var songId = -1L
    private var displayMode = SongVideoDisplayMode.InCover
    private var saving = false
    private var pendingSaveTransform: SongVideoTransform? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        songId = intent.getLongExtra(EXTRA_SONG_ID, -1L)
        displayMode =
            SongVideoDisplayMode.entries
                .firstOrNull { it.name == intent.getStringExtra(EXTRA_DISPLAY_MODE) }
                ?: SongVideoDisplayMode.InCover
        val aspectWidth = intent.getIntExtra(EXTRA_ASPECT_WIDTH, 0)
        val aspectHeight = intent.getIntExtra(EXTRA_ASPECT_HEIGHT, 0)
        val file = if (songId > 0L) SongVideoStore.find(this, songId) else null
        if (file == null) {
            finish()
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val aspectRatio =
            if (aspectWidth > 0 && aspectHeight > 0) {
                aspectWidth.toFloat() / aspectHeight.toFloat()
            } else {
                1f
            }
        val restoredTransform =
            savedInstanceState?.takeIf { it.getBoolean(STATE_SAVING, false) }?.let { state ->
                SongVideoTransform(
                    scale = state.getFloat(STATE_SCALE, 1f),
                    offsetX = state.getFloat(STATE_OFFSET_X, 0f),
                    offsetY = state.getFloat(STATE_OFFSET_Y, 0f),
                ).sanitized()
            }
        if (restoredTransform != null) {
            // A configuration change recreated the editor while Done was persisting. The write is
            // idempotent, so resume/finish it instead of dropping the user's confirmation.
            showEditor(file, restoredTransform, aspectRatio)
            saveTransform(restoredTransform)
        } else if (SongVideoStore.isConfigLoaded()) {
            showEditor(file, SongVideoStore.transformFor(this, songId, displayMode), aspectRatio)
        } else {
            lifecycleScope.launch {
                val initial = SongVideoStore.transformForLoaded(applicationContext, songId, displayMode)
                if (isDestroyed) return@launch
                showEditor(file, initial, aspectRatio)
            }
        }
    }

    private fun showEditor(
        file: File,
        initialTransform: SongVideoTransform,
        aspectRatio: Float,
    ) {
        setContent {
            SsilencceTheme {
                SongVideoCropScreen(
                    file = file,
                    displayMode = displayMode,
                    initialTransform = initialTransform,
                    aspectRatio = aspectRatio,
                    onDone = ::saveTransform,
                    onCancel = {
                        if (!saving) finish()
                    },
                )
            }
        }
    }

    private fun saveTransform(transform: SongVideoTransform) {
        if (saving) return
        saving = true
        pendingSaveTransform = transform
        val appContext = applicationContext
        val id = songId
        val mode = displayMode
        // Application-lifetime IO scope: the write still finishes if the editor activity is
        // destroyed or recreated for a configuration change mid-save.
        saveScope.launch {
            val saved = runCatching { SongVideoStore.setTransform(appContext, id, mode, transform) }.getOrDefault(false)
            withContext(Dispatchers.Main.immediate) {
                if (saved) {
                    saving = false
                    pendingSaveTransform = null
                    if (!isDestroyed && !isFinishing) finish()
                } else {
                    saving = false
                    pendingSaveTransform = null
                    if (!isDestroyed && !isFinishing) {
                        // Keep the editor open so the user can retry; never report success.
                        showToast(R.string.song_video_save_failed)
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val pending = pendingSaveTransform
        if (saving && pending != null) {
            outState.putBoolean(STATE_SAVING, true)
            outState.putFloat(STATE_SCALE, pending.scale)
            outState.putFloat(STATE_OFFSET_X, pending.offsetX)
            outState.putFloat(STATE_OFFSET_Y, pending.offsetY)
        }
    }

    companion object {
        private const val EXTRA_SONG_ID = "song_video_crop_song_id"
        private const val EXTRA_DISPLAY_MODE = "song_video_crop_mode"
        private const val EXTRA_ASPECT_WIDTH = "song_video_crop_aspect_width"
        private const val EXTRA_ASPECT_HEIGHT = "song_video_crop_aspect_height"
        private const val STATE_SAVING = "song_video_crop_saving"
        private const val STATE_SCALE = "song_video_crop_saving_scale"
        private const val STATE_OFFSET_X = "song_video_crop_saving_offset_x"
        private const val STATE_OFFSET_Y = "song_video_crop_saving_offset_y"

        private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun intent(
            context: Context,
            songId: Long,
            mode: SongVideoDisplayMode,
            aspectWidth: Int,
            aspectHeight: Int,
        ): Intent =
            Intent(context, SongVideoCropActivity::class.java)
                .putExtra(EXTRA_SONG_ID, songId)
                .putExtra(EXTRA_DISPLAY_MODE, mode.name)
                .putExtra(EXTRA_ASPECT_WIDTH, aspectWidth)
                .putExtra(EXTRA_ASPECT_HEIGHT, aspectHeight)
    }
}
