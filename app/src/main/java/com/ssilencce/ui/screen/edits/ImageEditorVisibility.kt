package com.ssilencce.ui.screen.edits

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks whether a full-screen image editor is covering Now Playing.
 *
 * A dialog leaves the underlying fragments resumed, so the cover pager cannot rely on
 * [androidx.fragment.app.Fragment.onPause] to release its auxiliary song-video player. It observes
 * this explicit visibility signal instead and restores the clip only when its own panel is still
 * the visible host.
 */
object ImageEditorVisibility {
    private val openState = MutableStateFlow(false)
    val isOpen: StateFlow<Boolean> = openState.asStateFlow()

    fun setOpen(open: Boolean) {
        openState.value = open
    }
}
