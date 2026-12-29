/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.component.compose.container

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ssilencce.R
import com.ssilencce.ui.component.feedback.AuroraFeedbackWindowHost
import com.ssilencce.ui.theme.SsilencceTheme

/**
 * View/XML bridge for [AuroraModalContent]: a transparent, full-screen DialogFragment host with
 * the shared Ssilencce theme. Subclasses return the content (usually [AuroraModalContent] or one
 * of the ready-made modals) and get the same scrim, insets and IME behaviour as Compose screens.
 */
abstract class AuroraModalDialogFragment : DialogFragment() {
    override fun getTheme(): Int = R.style.Theme_Ssilencce_Dialog_Fullscreen

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        super.onCreateDialog(savedInstanceState).apply {
            setCanceledOnTouchOutside(true)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    ModalContent()
                }
            }
        }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0f)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    @Composable
    protected abstract fun ModalContent()

    companion object {
        /** Guarded show used by the migrated player/lyrics/queue View hosts. */
        fun show(
            manager: FragmentManager,
            fragment: AuroraModalDialogFragment,
            tag: String,
        ) {
            if (manager.findFragmentByTag(tag) != null) return
            if (manager.isStateSaved) {
                manager.beginTransaction().add(fragment, tag).commitAllowingStateLoss()
            } else {
                fragment.show(manager, tag)
            }
        }
    }
}

/**
 * View/XML bridge for the platform bottom sheet: expanded state, shared theme and Compose content.
 * Content is expected to use [AuroraSheetSurface] (or a full-bleed surface) so the sheet matches
 * [AuroraSheet]. [SheetSwipeToDismiss] wraps the content so every sheet closes with a downward
 * drag, while inner lists keep scrolling first.
 */
abstract class AuroraSheetDialogFragment : BottomSheetDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        (dialog as? BottomSheetDialog)?.let {
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            it.behavior.skipCollapsed = true
            it.behavior.isHideable = true
            it.behavior.isDraggable = true
        }
        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    SheetSwipeToDismiss(onDismissRequest = { dismissAllowingStateLoss() }) {
                        Box {
                            SheetContent()
                            AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize())
                        }
                    }
                }
            }
        }

    @Composable
    protected abstract fun SheetContent()
}
