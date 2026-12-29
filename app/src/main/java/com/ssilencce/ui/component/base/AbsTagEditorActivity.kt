package com.ssilencce.ui.component.base

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.IntentCompat
import coil3.Image
import coil3.SingletonImageLoader
import coil3.dispose
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.target.Target
import coil3.toBitmap
import com.ssilencce.core.model.tag.CustomTagOperation
import com.ssilencce.core.sort.SortField
import com.ssilencce.core.sort.sortedByName
import com.ssilencce.data.local.EditTarget
import com.ssilencce.databinding.ActivityTagEditorBinding
import com.ssilencce.extensions.*
import com.ssilencce.extensions.resources.setupStatusBarForeground
import com.ssilencce.ui.component.compose.aurora.AuroraRibbon
import com.ssilencce.ui.component.feedback.attachViewFeedbackAnchor
import com.ssilencce.ui.dialogs.ComposeChoiceDialogFragment
import com.ssilencce.ui.screen.imagecrop.ImageCropContract
import com.ssilencce.ui.screen.imagecrop.ImageCropPresets
import com.ssilencce.ui.screen.imagecrop.ImageCropRequest
import com.ssilencce.ui.screen.imagecrop.ImageCropResult
import com.ssilencce.ui.screen.imagecrop.ImageCropSpec
import com.ssilencce.ui.screen.tageditor.TagEditorViewModel
import com.ssilencce.ui.theme.styleAuroraHierarchy
import com.ssilencce.util.Preferences
import org.jaudiotagger.tag.reference.GenreTypes

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsTagEditorActivity :
    AbsBaseActivity(),
    View.OnClickListener {
    protected abstract val viewModel: TagEditorViewModel

    protected lateinit var binding: ActivityTagEditorBinding
    private lateinit var cropImageLauncher: ActivityResultLauncher<ImageCropRequest>
    private lateinit var imagePickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var writeRequestLauncher: ActivityResultLauncher<IntentSenderRequest>

    protected open val imageCropSpec: ImageCropSpec
        get() = ImageCropPresets.TagCover

    protected fun getEditTarget() = IntentCompat.getParcelableExtra(intent, EXTRA_TARGET, EditTarget::class.java) ?: EditTarget.Companion.Empty

    protected abstract val placeholderDrawable: Drawable

    @SuppressLint("InlinedApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cropImageLauncher =
            registerForActivityResult(ImageCropContract()) { result ->
                when (result) {
                    is ImageCropResult.Success -> loadImageFromFile(result.uri)
                    ImageCropResult.LoadFailed -> showToast(com.ssilencce.R.string.image_crop_load_failed)
                    ImageCropResult.Cancelled -> Unit
                }
            }
        imagePickerLauncher =
            registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { result ->
                if (result != null) {
                    cropImageLauncher.launch(ImageCropRequest(result, imageCropSpec))
                }
            }
        writeRequestLauncher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
                if (it.resultCode == RESULT_OK) {
                    writeTags()
                }
            }
        supportFragmentManager.setFragmentResultListener(IMAGE_ACTION_REQUEST_KEY, this) { _, result ->
            onImageAction(result.getInt(ComposeChoiceDialogFragment.RESULT_SELECTED_INDEX, -1))
        }
        supportFragmentManager.setFragmentResultListener(GENRE_REQUEST_KEY, this) { _, result ->
            val index = result.getInt(ComposeChoiceDialogFragment.RESULT_SELECTED_INDEX, -1)
            defaultGenreTitles.getOrNull(index)?.let(::onDefaultGenreSelection)
        }

        binding = ActivityTagEditorBinding.inflate(layoutInflater)
        onWrapFieldViews(layoutInflater, binding.editorFieldContainer)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        feedbackAnchorDetach = attachViewFeedbackAnchor(binding.actionSave)

        binding.root.applyHorizontalWindowInsets()
        binding.container.applyImeScrollableInsets()
        binding.actionSave.applyBottomWindowInsets(ime = true)

        binding.image.setOnClickListener(this@AbsTagEditorActivity)
        binding.actionSave.setOnClickListener(this@AbsTagEditorActivity)
        binding.appBar.setupStatusBarForeground()
        if (Preferences.isAuroraAppearance) {
            styleAuroraHierarchy(binding.root)
            binding.root.addView(
                ComposeView(this).apply {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                    setContent { AuroraRibbon(Modifier.fillMaxSize()) }
                },
                0,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
        }
    }

    private var feedbackAnchorDetach: (() -> Unit)? = null

    override fun onDestroy() {
        feedbackAnchorDetach?.invoke()
        feedbackAnchorDetach = null
        binding.image.dispose()
        super.onDestroy()
    }

    override fun onClick(view: View) {
        when (view) {
            binding.image -> selectImage()
            binding.actionSave -> save()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    protected abstract fun onWrapFieldViews(
        inflater: LayoutInflater,
        parent: ViewGroup,
    )

    protected open fun onDefaultGenreSelection(genre: String) {}

    protected abstract fun downloadOnlineImage()

    protected abstract fun searchOnlineImage()

    protected abstract fun restoreImage()

    protected fun startImagePicker() {
        imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    protected open fun selectImage() {
        ComposeChoiceDialogFragment
            .newInstance(
                title = getString(com.ssilencce.R.string.update_image),
                options = imageActions,
                selectedIndex = -1,
                resultKey = IMAGE_ACTION_REQUEST_KEY,
            ).show(supportFragmentManager, "TAG_EDITOR_IMAGE_ACTIONS")
    }

    private fun onImageAction(which: Int) {
        when (which) {
            0 -> downloadOnlineImage()
            1 -> startImagePicker()
            2 -> searchOnlineImage()
            3 -> restoreImage()
            4 -> deleteImage()
        }
    }

    private val imageActions: List<String>
        get() =
            listOf(
                getString(com.ssilencce.R.string.download_image),
                getString(com.ssilencce.R.string.pick_from_local_storage),
                getString(com.ssilencce.R.string.web_search),
                getString(com.ssilencce.R.string.restore_default),
                getString(com.ssilencce.R.string.remove_cover),
            )

    private val defaultGenreTitles: List<String> by lazy {
        GenreTypes
            .getInstanceOf()
            .idToValueMap.values
            .sortedByName(SortField.Genre) { it }
    }

    protected open fun deleteImage() {
        setImageBitmap(null)
        viewModel.setPictureDeleted(true)
    }

    protected open fun loadImageFromUrl(url: String?) {
        SingletonImageLoader.get(this).enqueue(
            ImageRequest
                .Builder(this)
                .data(url)
                .crossfade(false)
                .target(imageViewTarget)
                .build(),
        )
    }

    protected open fun loadImageFromFile(selectedFileUri: Uri) {
        SingletonImageLoader.get(this).enqueue(
            ImageRequest
                .Builder(this)
                .data(selectedFileUri)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.READ_ONLY)
                .target(imageViewTarget)
                .build(),
        )
    }

    private val imageViewTarget: Target by lazy {
        object : coil3.target.ImageViewTarget(binding.image) {
            override fun onError(error: Image?) {
                super.onError(error)
                setImageBitmap(null)
            }

            override fun onSuccess(result: Image) {
                super.onSuccess(result)
                val albumArtBitmap = result.toBitmap()
                setImageBitmap(albumArtBitmap)
                viewModel.setPictureBitmap(albumArtBitmap)
            }
        }
    }

    protected fun setImageBitmap(bitmap: Bitmap?) {
        if (bitmap == null) {
            binding.image.setImageDrawable(placeholderDrawable)
        } else {
            binding.image.setImageBitmap(bitmap)
        }
    }

    protected open fun save() {
        hideSoftKeyboard()
        val uris = viewModel.writableUris
        if (uris.isEmpty()) {
            showToast(com.ssilencce.R.string.could_not_save_some_changes)
            return
        }
        if (hasR()) {
            val pendingIntent = MediaStore.createWriteRequest(contentResolver, uris)
            writeRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
        } else {
            writeTags()
        }
    }

    private fun writeTags() {
        viewModel.write(this, propertyMap, customTagOperations()).observe(this) { result ->
            if (result.isLoading) {
                binding.actionSave.hide()
                showToast(com.ssilencce.R.string.saving_changes)
            } else {
                binding.actionSave.show()
                if (result.isSuccess) {
                    showToast(com.ssilencce.R.string.changes_saved_successfully)
                } else {
                    showToast(com.ssilencce.R.string.could_not_save_some_changes)
                }
            }
        }
    }

    protected abstract val propertyMap: Map<String, String?>

    /** Custom tag operations requested by the editor; verified by read-back after writing. */
    protected open fun customTagOperations(): Map<String, CustomTagOperation> = emptyMap()

    protected fun selectDefaultGenre() {
        ComposeChoiceDialogFragment
            .newInstance(
                title = getString(com.ssilencce.R.string.genre),
                options = defaultGenreTitles,
                selectedIndex = -1,
                resultKey = GENRE_REQUEST_KEY,
            ).show(supportFragmentManager, "TAG_EDITOR_DEFAULT_GENRE")
    }

    companion object {
        const val EXTRA_TARGET = "extra_target"
        private const val IMAGE_ACTION_REQUEST_KEY = "tag_editor_image_action"
        private const val GENRE_REQUEST_KEY = "tag_editor_default_genre"
    }
}
