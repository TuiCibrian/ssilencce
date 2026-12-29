package com.ssilencce.ui.screen.player.video

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.data.local.video.SongVideoImportResult
import com.ssilencce.data.local.video.SongVideoStore
import kotlinx.coroutines.launch

/**
 * Tiny invisible host for the system photo picker. Keeping the launcher here means every caller
 * (song overflow, Now Playing overflow) can start the picker from a plain menu click without
 * owning an ActivityResult registration; the result is copied into [SongVideoStore] and every
 * visible cover refreshes through the store's revision flow.
 */
class SongVideoPickerActivity : ComponentActivity() {
    private var songId = -1L

    private val picker =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null || songId <= 0L) {
                finish()
                return@registerForActivityResult
            }
            lifecycleScope.launch {
                when (SongVideoStore.import(this@SongVideoPickerActivity, songId, uri)) {
                    is SongVideoImportResult.Success -> showMessage(R.string.song_video_saved)
                    SongVideoImportResult.TooLarge -> showMessage(R.string.song_video_too_large)
                    SongVideoImportResult.Unsupported -> showMessage(R.string.song_video_unsupported)
                    SongVideoImportResult.UnsafeGif -> showMessage(R.string.song_video_unsafe_gif)
                    SongVideoImportResult.Failed -> showMessage(R.string.song_video_import_failed)
                }
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        songId = intent.getLongExtra(EXTRA_SONG_ID, -1L)
        if (songId <= 0L) {
            finish()
            return
        }
        if (savedInstanceState == null) {
            picker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
            )
        }
    }

    private fun showMessage(
        @StringRes message: Int,
    ) {
        // This activity is an invisible picker host: there is no app content window to place a
        // snackbar in, so the result uses the platform toast.
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val EXTRA_SONG_ID = "song_video_song_id"

        fun intent(
            context: Context,
            songId: Long,
        ): Intent =
            Intent(context, SongVideoPickerActivity::class.java)
                .putExtra(EXTRA_SONG_ID, songId)
    }
}
