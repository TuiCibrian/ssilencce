package com.ssilencce.ui.screen.edits

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.os.BundleCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.ssilencce.R
import com.ssilencce.core.model.edits.ImageEdit
import com.ssilencce.data.model.Song
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.serialization.json.Json
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * Full-screen host of [ImageEditorScreen]. The edit model lives in the ViewModel, so rotating the
 * device keeps the draft; the dialog is not cancelable by an outside tap, and back persists the
 * draft before dismissing.
 */
class ImageEditorDialogFragment : DialogFragment() {
    private val song: Song
        get() = BundleCompat.getParcelable(requireArguments(), EXTRA_SONG, Song::class.java) ?: Song.emptySong

    private val allLines: List<String>
        get() = requireArguments().getStringArrayList(EXTRA_ALL_LINES).orEmpty()

    private val selectedLines: List<String>
        get() = requireArguments().getStringArrayList(EXTRA_SELECTED_LINES).orEmpty()

    private val initialEdit: ImageEdit?
        get() =
            requireArguments().getString(EXTRA_INITIAL_EDIT)?.let { encoded ->
                runCatching { JSON.decodeFromString(ImageEdit.serializer(), encoded) }.getOrNull()
            }

    private val lineStarts: LongArray?
        get() = requireArguments().getLongArray(EXTRA_LINE_STARTS)

    private val editorViewModel: ImageEditorViewModel by viewModel {
        parametersOf(song, allLines, selectedLines, initialEdit, lineStarts)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.Theme_Ssilencce_Dialog_Fullscreen)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme(darkTheme = true, blackTheme = true, dynamicColor = false) {
                    ImageEditorScreen(
                        viewModel = editorViewModel,
                        onClose = { dismissAllowingStateLoss() },
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        dialog?.setCanceledOnTouchOutside(false)
    }

    override fun onStart() {
        super.onStart()
        ImageEditorVisibility.setOpen(true)
    }

    override fun onPause() {
        super.onPause()
        editorViewModel.persistDraft()
    }

    override fun onStop() {
        super.onStop()
        // The media exporters are only allowed to run while the editor is on screen.
        editorViewModel.cancelExport()
    }

    override fun onCancel(dialog: DialogInterface) {
        // Back/escape persists the draft first; the ViewModel emits Close when it is done.
        editorViewModel.requestClose()
    }

    override fun onDismiss(dialog: DialogInterface) {
        ImageEditorVisibility.setOpen(false)
        runCatching { editorViewModel.persistDraft() }
        super.onDismiss(dialog)
    }

    override fun onDestroy() {
        ImageEditorVisibility.setOpen(false)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ImageEditorDialogFragment"
        private const val EXTRA_SONG = "song"
        private const val EXTRA_ALL_LINES = "all_lines"
        private const val EXTRA_SELECTED_LINES = "selected_lines"
        private const val EXTRA_INITIAL_EDIT = "initial_edit"
        private const val EXTRA_LINE_STARTS = "line_starts"
        private val JSON = Json { ignoreUnknownKeys = true }

        /**
         * Opens the editor for [song]. [initialEdit] is an optional generic prefill: its format,
         * template, caption, cover file names and recap page are used as the starting draft (used
         * by the recap story Share action). A prefill can be launched without a song.
         * [lineStarts] optionally carries the synced start of every [allLines] entry so the
         * Instagram Story preset can find a repeated lyric line.
         */
        fun show(
            fragmentManager: FragmentManager,
            song: Song,
            allLines: List<String>,
            selectedLines: List<String>,
            initialEdit: ImageEdit? = null,
            lineStarts: LongArray? = null,
        ) {
            if (fragmentManager.isStateSaved || (song == Song.emptySong && initialEdit == null)) return
            ImageEditorDialogFragment()
                .apply {
                    arguments =
                        Bundle().apply {
                            putParcelable(EXTRA_SONG, song)
                            putStringArrayList(EXTRA_ALL_LINES, ArrayList(allLines))
                            putStringArrayList(EXTRA_SELECTED_LINES, ArrayList(selectedLines))
                            lineStarts?.let { putLongArray(EXTRA_LINE_STARTS, it) }
                            initialEdit?.let { edit ->
                                putString(EXTRA_INITIAL_EDIT, JSON.encodeToString(ImageEdit.serializer(), edit))
                            }
                        }
                }.show(fragmentManager, TAG)
        }
    }
}
