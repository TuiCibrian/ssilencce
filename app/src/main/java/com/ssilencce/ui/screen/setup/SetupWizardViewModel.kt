/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.ui.screen.setup

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.data.local.LibraryRescan
import com.ssilencce.data.local.SafVolume
import com.ssilencce.data.local.SafVolumeAccess
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.room.InclExclDao
import com.ssilencce.data.local.room.InclExclEntity
import com.ssilencce.data.model.UserProfile
import com.ssilencce.util.FileUtil
import com.ssilencce.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class SetupWizardStep {
    Welcome,
    Profile,
    Folders,
    StorageAccess,
    Scanning,
    Finish,
    ;

    fun next(): SetupWizardStep? = entries.getOrNull(ordinal + 1)

    fun previous(): SetupWizardStep? = entries.getOrNull(ordinal - 1)
}

sealed interface SetupScanState {
    data object Idle : SetupScanState

    data object Scanning : SetupScanState

    data class Finished(
        val scannedPaths: Int,
    ) : SetupScanState
}

data class SetupWizardUiState(
    val step: SetupWizardStep = SetupWizardStep.Welcome,
    val loading: Boolean = true,
    val mainFolder: String = "",
    val includeFolders: List<String> = emptyList(),
    val excludeFolders: List<String> = emptyList(),
    val autoRescan: Boolean = false,
    val safVolumes: List<SafVolume> = emptyList(),
    val safError: Boolean = false,
    val scanState: SetupScanState = SetupScanState.Idle,
    val saving: Boolean = false,
    val saveCompleted: Boolean = false,
    val saveFailed: Boolean = false,
    val profileUsername: String = "",
    val profileBio: String = "",
    val profileAvatarPath: String? = null,
    val profileAvatarUpdatedAt: Long = 0L,
    val profileNewAvatar: Uri? = null,
    val profileRemoveAvatar: Boolean = false,
    val profileStepSkipped: Boolean = false,
)

class SetupWizardViewModel(
    private val application: Application,
    private val repository: Repository,
    private val inclExclDao: InclExclDao,
    private val userProfileStore: UserProfileStore,
) : ViewModel() {
    private val _state = MutableStateFlow(SetupWizardUiState())
    val state: StateFlow<SetupWizardUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded =
                withContext(Dispatchers.IO) {
                    runCatching {
                        // Seeding the default exclusions here keeps the summary accurate and
                        // mirrors what LibraryViewModel would do on its first load.
                        if (!Preferences.initializedBlacklist) {
                            repository.initializeBlacklist()
                            Preferences.initializedBlacklist = true
                        }
                        LoadedFolders(
                            includeFolders =
                                inclExclDao
                                    .getPaths(InclExclDao.WHITELIST)
                                    .map { it.path }
                                    .sortedWith(String.CASE_INSENSITIVE_ORDER),
                            excludeFolders =
                                inclExclDao
                                    .getPaths(InclExclDao.BLACKLIST)
                                    .map { it.path }
                                    .sortedWith(String.CASE_INSENSITIVE_ORDER),
                            mainFolder = Preferences.startDirectory.path,
                            autoRescan = Preferences.autoRescanOnMediaMount,
                            safVolumes = SafVolumeAccess.volumes(application),
                            profile = userProfileStore.profile(),
                        )
                    }.getOrElse { error ->
                        Log.e(TAG, "Couldn't load the current library folders", error)
                        LoadedFolders(
                            includeFolders = emptyList(),
                            excludeFolders = emptyList(),
                            mainFolder = FileUtil.getDefaultStartDirectory().path,
                            autoRescan = false,
                            safVolumes = emptyList(),
                            profile = UserProfile.Empty,
                        )
                    }
                }
            _state.update {
                it.copy(
                    loading = false,
                    includeFolders = loaded.includeFolders,
                    excludeFolders = loaded.excludeFolders,
                    mainFolder = loaded.mainFolder,
                    autoRescan = loaded.autoRescan,
                    safVolumes = loaded.safVolumes,
                    profileUsername = loaded.profile.username,
                    profileBio = loaded.profile.bio,
                    profileAvatarPath = loaded.profile.avatarPath,
                    profileAvatarUpdatedAt = loaded.profile.avatarUpdatedAt,
                )
            }
        }
    }

    fun next() {
        val nextStep = _state.value.step.next() ?: return
        _state.update { it.copy(step = nextStep) }
    }

    fun previous(): Boolean {
        val previousStep = _state.value.step.previous() ?: return false
        _state.update { it.copy(step = previousStep) }
        return true
    }

    fun setMainFolder(path: String) {
        _state.update { it.copy(mainFolder = path, scanState = SetupScanState.Idle) }
    }

    fun resetMainFolder() {
        viewModelScope.launch {
            val defaultFolder =
                withContext(Dispatchers.IO) {
                    FileUtil.getDefaultStartDirectory().path
                }
            setMainFolder(defaultFolder)
        }
    }

    fun addIncludeFolder(path: String) {
        _state.update { current ->
            current.copy(
                includeFolders =
                    (current.includeFolders + path)
                        .distinct()
                        .sortedWith(String.CASE_INSENSITIVE_ORDER),
                excludeFolders = current.excludeFolders - path,
                scanState = SetupScanState.Idle,
            )
        }
    }

    fun removeIncludeFolder(path: String) {
        _state.update { it.copy(includeFolders = it.includeFolders - path, scanState = SetupScanState.Idle) }
    }

    fun addExcludeFolder(path: String) {
        _state.update { current ->
            current.copy(
                excludeFolders =
                    (current.excludeFolders + path)
                        .distinct()
                        .sortedWith(String.CASE_INSENSITIVE_ORDER),
                includeFolders = current.includeFolders - path,
                scanState = SetupScanState.Idle,
            )
        }
    }

    fun removeExcludeFolder(path: String) {
        _state.update { it.copy(excludeFolders = it.excludeFolders - path, scanState = SetupScanState.Idle) }
    }

    fun setAutoRescan(enabled: Boolean) {
        _state.update { it.copy(autoRescan = enabled) }
    }

    fun setProfileUsername(username: String) {
        _state.update {
            it.copy(
                profileUsername = username.take(UserProfileStore.MAX_USERNAME_CHARS),
                profileStepSkipped = false,
            )
        }
    }

    fun setProfileBio(bio: String) {
        _state.update {
            it.copy(
                profileBio = bio.take(UserProfileStore.MAX_BIO_CHARS),
                profileStepSkipped = false,
            )
        }
    }

    fun setProfileAvatar(uri: Uri) {
        _state.update {
            it.copy(
                profileNewAvatar = uri,
                profileRemoveAvatar = false,
                profileStepSkipped = false,
            )
        }
    }

    fun removeProfileAvatar() {
        _state.update {
            it.copy(
                profileNewAvatar = null,
                profileRemoveAvatar = true,
                profileStepSkipped = false,
            )
        }
    }

    fun skipProfileStep() {
        if (_state.value.step != SetupWizardStep.Profile) return
        _state.update { it.copy(profileStepSkipped = true) }
        next()
    }

    fun addSafVolume(uri: Uri) {
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) { SafVolumeAccess.add(application, uri) }
            val volumes = if (added) withContext(Dispatchers.IO) { SafVolumeAccess.volumes(application) } else null
            _state.update {
                if (volumes != null) {
                    it.copy(safVolumes = volumes, safError = false)
                } else {
                    it.copy(safError = true)
                }
            }
        }
    }

    fun removeSafVolume(uriString: String) {
        viewModelScope.launch {
            val volumes =
                withContext(Dispatchers.IO) {
                    SafVolumeAccess.remove(application, uriString)
                    SafVolumeAccess.volumes(application)
                }
            _state.update { it.copy(safVolumes = volumes, safError = false) }
        }
    }

    fun rescan() {
        if (_state.value.scanState is SetupScanState.Scanning) return
        val includeFolders = _state.value.includeFolders
        val mainFolder = _state.value.mainFolder
        _state.update { it.copy(scanState = SetupScanState.Scanning) }
        viewModelScope.launch {
            val scanned =
                try {
                    LibraryRescan.scan(
                        application,
                        includeFolders = includeFolders,
                        mainFolder = mainFolder,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Couldn't rescan the library", e)
                    0
                }
            _state.update { it.copy(scanState = SetupScanState.Finished(scanned)) }
        }
    }

    fun save() {
        if (_state.value.saving || _state.value.saveCompleted) return
        val snapshot = _state.value
        _state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    persist(snapshot)
                }
                _state.update { it.copy(saving = false, saveCompleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Couldn't save the setup wizard choices", e)
                _state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    fun completeWithoutSaving() {
        Preferences.setupWizardCompleted = true
    }

    private suspend fun persist(state: SetupWizardUiState) {
        val includeEntities = state.includeFolders.map { InclExclEntity(it, InclExclDao.WHITELIST) }
        val excludeEntities = state.excludeFolders.map { InclExclEntity(it, InclExclDao.BLACKLIST) }
        inclExclDao.clearPaths(InclExclDao.WHITELIST)
        if (includeEntities.isNotEmpty()) {
            inclExclDao.insertPaths(includeEntities)
        }
        inclExclDao.clearPaths(InclExclDao.BLACKLIST)
        if (excludeEntities.isNotEmpty()) {
            inclExclDao.insertPaths(excludeEntities)
        }
        if (includeEntities.isNotEmpty()) {
            Preferences.whitelistEnabled = true
        }
        if (excludeEntities.isNotEmpty()) {
            Preferences.blacklistEnabled = true
        }
        if (state.mainFolder.isNotBlank()) {
            Preferences.startDirectory = File(state.mainFolder)
        }
        Preferences.autoRescanOnMediaMount = state.autoRescan
        if (!state.profileStepSkipped) {
            userProfileStore.saveIdentity(state.profileUsername, state.profileBio)
            when {
                state.profileNewAvatar != null -> userProfileStore.saveAvatar(state.profileNewAvatar)
                state.profileRemoveAvatar -> userProfileStore.removeAvatar()
            }
        }
        Preferences.setupWizardCompleted = true
    }

    private data class LoadedFolders(
        val includeFolders: List<String>,
        val excludeFolders: List<String>,
        val mainFolder: String,
        val autoRescan: Boolean,
        val safVolumes: List<SafVolume>,
        val profile: UserProfile,
    )

    private companion object {
        const val TAG = "SetupWizard"
    }
}
