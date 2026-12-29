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

package com.ssilencce.ui.component.feedback

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ssilencce.ui.component.base.AbsSlidingMusicPanelActivity
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/**
 * Tracks the resumed app activity, the topmost Compose dialog/sheet feedback host and one
 * lightweight snackbar overlay per activity/dialog window. Overlays are created on demand (first
 * message) and disposed with the window, so no Compose tree is kept alive while the user is not
 * in the app.
 */
internal object FeedbackHostRegistry : Application.ActivityLifecycleCallbacks {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var resumedActivity: WeakReference<Activity>? = null
    private val activityOverlays = WeakHashMap<Activity, FeedbackOverlayView>()
    private val dialogOverlays = WeakHashMap<Dialog, FeedbackOverlayView>()
    private val windowHosts = mutableListOf<FeedbackSink>()
    private var fallbackContext: Context? = null
    private var registered = false

    fun register(application: Application) {
        fallbackContext = application
        if (registered) return
        registered = true
        application.registerActivityLifecycleCallbacks(this)
    }

    fun registerWindowHost(sink: FeedbackSink) {
        if (windowHosts.none { it === sink }) windowHosts += sink
    }

    fun unregisterWindowHost(sink: FeedbackSink) {
        windowHosts.removeAll { it === sink }
    }

    fun show(message: FeedbackMessage) {
        runOnMain {
            // A Compose modal/sheet window owns its own host and sits above the activity window.
            val windowHost = windowHosts.lastOrNull()
            if (windowHost != null) {
                windowHost.enqueue(message)
                return@runOnMain
            }
            val activity = visibleActivity()
            val overlay = activity?.let(::overlayFor)
            if (overlay == null) {
                fallbackContext?.let { context ->
                    AuroraFeedback.fallbackToast(context, message.text, message.long)
                }
            } else {
                overlay.enqueue(message)
            }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun visibleActivity(): Activity? {
        val activity = resumedActivity?.get() ?: return null
        if (activity.isFinishing || activity.isDestroyed) return null
        return activity
    }

    private fun overlayFor(activity: Activity): FeedbackOverlayView? {
        val componentActivity = activity as? ComponentActivity ?: return null
        if (!componentActivity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return null
        val dialog = visibleDialog(activity)
        if (dialog != null) return overlayForDialog(componentActivity, dialog)
        activityOverlays[activity]?.let { return it }
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return null
        val overlay = FeedbackOverlayView(activity, componentActivity, useActivityChrome = true)
        return try {
            addOverlay(overlay, content, componentActivity)
            activityOverlays[activity] = overlay
            overlay
        } catch (error: RuntimeException) {
            null
        }
    }

    private fun overlayForDialog(
        activity: ComponentActivity,
        dialog: Dialog,
    ): FeedbackOverlayView? {
        dialogOverlays[dialog]?.let { return it }
        val content = dialog.window?.decorView as? ViewGroup ?: return null
        val overlay = FeedbackOverlayView(dialog.context, activity, useActivityChrome = false)
        return try {
            addOverlay(overlay, content, activity)
            content.addOnAttachStateChangeListener(
                object : android.view.View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: android.view.View) = Unit

                    override fun onViewDetachedFromWindow(view: android.view.View) {
                        dialogOverlays.remove(dialog)?.release()
                    }
                },
            )
            dialogOverlays[dialog] = overlay
            overlay
        } catch (error: RuntimeException) {
            null
        }
    }

    private fun addOverlay(
        overlay: FeedbackOverlayView,
        content: ViewGroup,
        activity: ComponentActivity,
    ) {
        overlay.setViewTreeLifecycleOwner(activity)
        overlay.setViewTreeSavedStateRegistryOwner(activity)
        overlay.setViewTreeViewModelStoreOwner(activity)
        content.addView(
            overlay,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    private fun visibleDialog(activity: Activity): Dialog? {
        val manager = (activity as? FragmentActivity)?.supportFragmentManager ?: return null
        return manager.fragments
            .asReversed()
            .firstNotNullOfOrNull { findDialog(it) }
            ?.dialog
            ?.takeIf { it.isShowing }
    }

    private fun findDialog(fragment: Fragment): DialogFragment? {
        if (fragment is DialogFragment &&
            fragment.isVisible &&
            fragment.showsDialog &&
            fragment.dialog?.isShowing == true
        ) {
            return fragment
        }
        return fragment.childFragmentManager.fragments
            .asReversed()
            .firstNotNullOfOrNull { findDialog(it) }
    }

    override fun onActivityResumed(activity: Activity) {
        resumedActivity = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumedActivity?.get() === activity) {
            resumedActivity = null
        }
    }

    override fun onActivityDestroyed(activity: Activity) {
        activityOverlays.remove(activity)?.release()
        if (resumedActivity?.get() === activity) {
            resumedActivity = null
        }
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit
}

/** Tiny full-window host that draws only the snackbar; it never intercepts other touches. */
internal class FeedbackOverlayView(
    context: Context,
    private val activity: ComponentActivity,
    private val useActivityChrome: Boolean,
) : android.widget.FrameLayout(context) {
    private val overlay =
        AuroraSnackbarOverlay(
            context = context,
            shellActivity = if (useActivityChrome) activity as? AbsSlidingMusicPanelActivity else null,
        )
    private var released = false

    init {
        isClickable = false
        isFocusable = false
        clipChildren = false
        addView(
            overlay,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT,
            ),
        )
    }

    fun enqueue(message: FeedbackMessage) {
        if (released) return
        overlay.enqueue(message)
    }

    fun release() {
        if (released) return
        released = true
        overlay.release()
        (parent as? ViewGroup)?.removeView(this)
    }
}
