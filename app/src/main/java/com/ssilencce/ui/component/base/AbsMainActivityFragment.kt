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

import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.LayoutRes
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.core.view.isGone
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ssilencce.R
import com.ssilencce.coil.CustomArtistImageManager
import com.ssilencce.core.model.CategoryInfo
import com.ssilencce.core.model.MediaEvent
import com.ssilencce.data.model.Artist
import com.ssilencce.extensions.applyWindowInsets
import com.ssilencce.extensions.dip
import com.ssilencce.extensions.isLandscape
import com.ssilencce.ui.component.feedback.AuroraFeedback
import com.ssilencce.ui.component.views.TopAppBarLayout
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.imagecrop.ImageCropContract
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.ImageCropRequest
import com.ssilencce.ui.screen.imagecrop.ImageCropResult
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.theme.styleAuroraHierarchy
import com.ssilencce.util.OPEN_ON_PLAY
import com.ssilencce.util.PLAY_ON_STARTUP_MODE
import com.ssilencce.util.PlayOnStartupMode
import com.ssilencce.util.PlayOnStartupMode.Companion.WITH_EXPANDED_PLAYER
import com.ssilencce.util.Preferences
import com.ssilencce.util.Preferences.requireString
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsMainActivityFragment
    @JvmOverloads
    constructor(
        @LayoutRes layoutRes: Int = 0,
    ) : Fragment(layoutRes),
        MenuProvider {
        val playerViewModel: PlayerViewModel by activityViewModel()
        val libraryViewModel: LibraryViewModel by activityViewModel()

        protected val preferences: SharedPreferences by inject()
        protected val customArtistImageManager: CustomArtistImageManager by inject()
        protected val mainActivity: MainActivity
            get() = requireActivity() as MainActivity

        private lateinit var cropArtistImageLauncher: ActivityResultLauncher<ImageCropRequest>
        private lateinit var pickArtistImageLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private lateinit var pickArtistImageLegacyLauncher: ActivityResultLauncher<String>
        private var pendingArtistImageTarget: ArtistImageTarget? = null
        private var seenArtistImageRevision: Long = -1L

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            cropArtistImageLauncher =
                registerForActivityResult(ImageCropContract()) { result ->
                    when (result) {
                        is ImageCropResult.Success -> {
                            handleCroppedArtistImage(result.uri)
                        }

                        ImageCropResult.LoadFailed -> {
                            handleCroppedArtistImage(null)
                            AuroraFeedback.show(R.string.image_crop_load_failed)
                        }

                        ImageCropResult.Cancelled -> {
                            handleCroppedArtistImage(null)
                        }
                    }
                }
            pickArtistImageLauncher =
                registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    handlePickedArtistImage(uri)
                }
            pickArtistImageLegacyLauncher =
                registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                    handlePickedArtistImage(uri)
                }
            pendingArtistImageTarget =
                savedInstanceState
                    ?.takeIf { it.containsKey(STATE_ARTIST_IMAGE_ID) }
                    ?.let { state ->
                        val name = state.getString(STATE_ARTIST_IMAGE_NAME) ?: return@let null
                        ArtistImageTarget(state.getLong(STATE_ARTIST_IMAGE_ID), name)
                    }
        }

        override fun onSaveInstanceState(outState: Bundle) {
            super.onSaveInstanceState(outState)
            pendingArtistImageTarget?.let { target ->
                outState.putLong(STATE_ARTIST_IMAGE_ID, target.id)
                outState.putString(STATE_ARTIST_IMAGE_NAME, target.name)
            }
        }

        override fun onStart() {
            super.onStart()
            if (seenArtistImageRevision >= 0L) {
                val revision = customArtistImageManager.revision
                if (revision != seenArtistImageRevision) {
                    seenArtistImageRevision = revision
                    onArtistImageChanged()
                }
            }
        }

        fun requestArtistImagePick(artist: Artist): Boolean {
            if (!canManageArtistImage(artist)) return false
            pendingArtistImageTarget = ArtistImageTarget(artist.id, artist.name)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pickArtistImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                pickArtistImageLegacyLauncher.launch("image/*")
            }
            return true
        }

        fun requestArtistImageReset(artist: Artist): Boolean {
            if (!canManageArtistImage(artist)) return false
            val manager = customArtistImageManager
            if (!manager.hasCustomImage(artist.id, artist.name)) {
                AuroraFeedback.show(R.string.there_is_nothing_to_reset)
                return true
            }
            lifecycleScope.launch {
                val success = runCatching { manager.removeCustomImage(artist.id, artist.name) }.getOrDefault(false)
                AuroraFeedback.show(if (success) R.string.artist_image_reset else R.string.artist_image_reset_failed)
            }
            return true
        }

        private fun handlePickedArtistImage(uri: Uri?) {
            if (uri == null) {
                pendingArtistImageTarget = null
                return
            }
            if (pendingArtistImageTarget == null) return
            cropArtistImageLauncher.launch(ImageCropRequest(uri, ImageCropPresets.ArtistImage))
        }

        private fun handleCroppedArtistImage(uri: Uri?) {
            val target = pendingArtistImageTarget
            pendingArtistImageTarget = null
            if (uri == null || target == null) return
            val manager = customArtistImageManager
            lifecycleScope.launch {
                val success = runCatching { manager.setCustomImage(target.id, target.name, uri) }.getOrDefault(false)
                AuroraFeedback.show(if (success) R.string.artist_image_updated else R.string.artist_image_update_failed)
            }
        }

        private fun canManageArtistImage(artist: Artist): Boolean = artist.id != Artist.empty.id && !artist.isComposer && artist.name.isNotBlank() && artist.name != "-"

        protected open fun onArtistImageChanged() {}

        override fun onViewCreated(
            view: View,
            savedInstanceState: Bundle?,
        ) {
            super.onViewCreated(view, savedInstanceState)
            val menuHost: MenuHost = requireActivity()
            menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.STARTED)
            if (Preferences.isAuroraAppearance) {
                view.post {
                    if (this.view === view && isAdded) {
                        styleAuroraHierarchy(view)
                        val appBar = view.findViewById<View>(R.id.appBarLayout) as? TopAppBarLayout
                        val destination = mainActivity.auroraDestination
                        if (appBar != null && CategoryInfo.Category.entries.any { it.id == destination }) {
                            appBar.toolbar.setNavigationIcon(R.drawable.ic_menu_24dp)
                            appBar.toolbar.navigationContentDescription = getString(R.string.aurora_library_drawer)
                            appBar.toolbar.setNavigationOnClickListener { mainActivity.showAuroraLibraryMenu() }
                        }
                    }
                }
            }
            seenArtistImageRevision = customArtistImageManager.revision
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    customArtistImageManager.changes.collect {
                        seenArtistImageRevision = customArtistImageManager.revision
                        onArtistImageChanged()
                    }
                }
            }
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    playerViewModel.mediaEvent.collect {
                        when (it) {
                            MediaEvent.FavoriteContentChanged -> {
                                onFavoriteContentChanged()
                            }

                            MediaEvent.MediaContentChanged -> {
                                onMediaContentChanged()
                            }

                            MediaEvent.PlaybackRestored -> {
                                val mode = preferences.requireString(PLAY_ON_STARTUP_MODE, PlayOnStartupMode.NEVER)
                                if (mode == WITH_EXPANDED_PLAYER) {
                                    mainActivity.expandPanel()
                                }
                            }

                            MediaEvent.PlaybackStarted -> {
                                if (preferences.getBoolean(OPEN_ON_PLAY, false)) {
                                    mainActivity.expandPanel()
                                }
                            }
                        }
                    }
                }
            }
        }

        protected open fun onMediaContentChanged() {}

        protected open fun onFavoriteContentChanged() {}

        protected fun applyWindowInsetsFromView(view: View) {
            view.applyWindowInsets(
                left = isLandscape() && mainActivity.navigationView.isGone,
                right = true,
                bottom = true,
            )
        }

        protected fun checkForMargins(view: View) {
            if (mainActivity.isBottomNavVisible) {
                view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    bottomMargin = mainActivity.navigationHeight
                }
            }
        }

        private data class ArtistImageTarget(
            val id: Long,
            val name: String,
        )

        private companion object {
            const val STATE_ARTIST_IMAGE_ID = "artist_image_target_id"
            const val STATE_ARTIST_IMAGE_NAME = "artist_image_target_name"
        }
    }
