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

package com.ssilencce.ui.dialogs.songs

import android.app.Activity
import android.app.PendingIntent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.data.model.Song
import com.ssilencce.extensions.EXTRA_SONGS
import com.ssilencce.extensions.files.isSAFAccessGranted
import com.ssilencce.extensions.files.isSAFRequiredForSongs
import com.ssilencce.extensions.media.displayTitle
import com.ssilencce.extensions.showToast
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.AuroraLoadingIndicator
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ConfirmModal
import com.ssilencce.ui.dialogs.SAFDialog
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.util.MusicUtil
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
class DeleteSongsDialog :
    AuroraModalDialogFragment(),
    SAFDialog.SAFResultListener {
    private val libraryViewModel: LibraryViewModel by activityViewModel()

    private lateinit var songs: MutableList<Song>

    private var songsToDelete: List<Song>? = null
    private var deleting by mutableStateOf(false)
    private var deleteDone by mutableStateOf(0)
    private var deleteTotal by mutableStateOf(0)
    private var deleteProgressText by mutableStateOf<String?>(null)
    private var failureMessage by mutableStateOf<String?>(null)
    private var deleteRequestStarted by mutableStateOf(false)

    private val deleteResultLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                libraryViewModel.deleteSongs(songs)
            }
            dismissAllowingStateLoss()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        songs =
            BundleCompat
                .getParcelableArrayList(requireArguments(), EXTRA_SONGS, Song::class.java)!!
                .distinct()
                .toMutableList()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun createDeleteRequest(uris: List<Uri>): PendingIntent =
        if (Preferences.trashMusicFiles) {
            MediaStore.createTrashRequest(requireActivity().contentResolver, uris, true)
        } else {
            MediaStore.createDeleteRequest(requireActivity().contentResolver, uris)
        }

    @Composable
    override fun ModalContent() {
        failureMessage?.let { message ->
            ConfirmModal(
                title = stringResource(R.string.delete_songs_title),
                message = message,
                confirmLabel = stringResource(R.string.close_action),
                dismissLabel = null,
                onConfirm = { dismissAllowingStateLoss() },
                onDismissRequest = { dismissAllowingStateLoss() },
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!deleteRequestStarted) {
                LaunchedEffect(Unit) {
                    deleteRequestStarted = true
                    launchSystemDeleteRequest()
                }
            }
            AuroraModalContent(
                title =
                    stringResource(
                        if (songs.size == 1) R.string.delete_song_title else R.string.delete_songs_title,
                    ),
                onDismissRequest = {},
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    AuroraLoadingIndicator()
                }
                Text(
                    text = stringResource(R.string.deleting_songs),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        } else {
            DeleteConfirmContent(
                songs = songs,
                deleting = deleting,
                deleteDone = deleteDone,
                deleteTotal = deleteTotal,
                deleteProgressText = deleteProgressText,
                onConfirm = { onStartDeletion(songs) },
                onDismiss = { dismissAllowingStateLoss() },
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun launchSystemDeleteRequest() {
        try {
            val pendingIntent = createDeleteRequest(songs.map { it.uri })
            deleteResultLauncher.launch(
                IntentSenderRequest.Builder(pendingIntent.intentSender).build(),
            )
        } catch (t: Throwable) {
            failureMessage =
                getString(
                    R.string.saf_delete_failed,
                    t.localizedMessage ?: t.javaClass.simpleName,
                )
        }
    }

    private fun onStartDeletion(songsToDelete: List<Song>) {
        if (deleting) return
        this.songsToDelete = ArrayList(songsToDelete)
        if (!songsToDelete.isSAFRequiredForSongs()) {
            onDeleteSongs(songsToDelete)
        } else {
            if (requireContext().isSAFAccessGranted()) {
                onDeleteSongs(songsToDelete)
            } else {
                SAFDialog.show(this)
            }
        }
    }

    override fun onSAFResult(treeUri: Uri?) {
        if (treeUri != null) {
            onDeleteSongs(songsToDelete)
        }
    }

    private fun onDeleteSongs(songs: List<Song>?) {
        if (songs.isNullOrEmpty() || deleting) {
            return
        }

        deleting = true
        deleteDone = 0
        deleteTotal = songs.size
        deleteProgressText = getString(R.string.deleting_songs)

        lifecycleScope.launch {
            withContext(IO) {
                try {
                    MusicUtil.deleteTracks(
                        requireContext(),
                        songs,
                        onProgress = { song: Song, progress: Int, max: Int ->
                            activity?.runOnUiThread {
                                deleteDone = progress
                                deleteTotal = max
                                deleteProgressText =
                                    getString(
                                        R.string.song_x_of_x,
                                        progress,
                                        max,
                                        song.displayTitle(),
                                    )
                            }
                        },
                        onCompleted = { deleted ->
                            activity?.runOnUiThread {
                                showToast(
                                    if (deleted == 1) {
                                        getString(R.string.deleted_one_song)
                                    } else {
                                        getString(R.string.deleted_x_songs, deleted)
                                    },
                                )
                                dismissAllowingStateLoss()
                            }
                        },
                    )
                } catch (t: Throwable) {
                    Log.e("DeleteSongsDialog", "${songs.size} song deletion failed", t)
                    activity?.runOnUiThread {
                        deleting = false
                        failureMessage =
                            getString(
                                R.string.saf_delete_failed,
                                t.localizedMessage ?: t.javaClass.simpleName,
                            )
                    }
                }
            }
        }
    }

    companion object {
        fun create(song: Song): DeleteSongsDialog = create(listOf(song))

        fun create(songs: List<Song>): DeleteSongsDialog =
            DeleteSongsDialog().withArgs {
                putParcelableArrayList(EXTRA_SONGS, ArrayList(songs))
            }
    }
}

@Composable
private fun DeleteConfirmContent(
    songs: List<Song>,
    deleting: Boolean,
    deleteDone: Int,
    deleteTotal: Int,
    deleteProgressText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title =
        stringResource(
            if (songs.size == 1) R.string.delete_song_title else R.string.delete_songs_title,
        )
    if (deleting) {
        AuroraModalContent(
            title = title,
            onDismissRequest = {},
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LinearProgressIndicator(
                    progress = {
                        if (deleteTotal == 0) 0f else deleteDone.toFloat() / deleteTotal
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = deleteProgressText ?: stringResource(R.string.deleting_songs),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    } else {
        ConfirmModal(
            title = title,
            message =
                if (songs.size == 1) {
                    stringResource(R.string.delete_the_song_x, songs[0].displayTitle())
                } else {
                    stringResource(R.string.delete_x_songs, songs.size)
                },
            confirmLabel = stringResource(R.string.delete_action),
            dismissLabel = stringResource(R.string.action_cancel),
            destructive = true,
            onConfirm = onConfirm,
            onDismissRequest = onDismiss,
        )
    }
}
