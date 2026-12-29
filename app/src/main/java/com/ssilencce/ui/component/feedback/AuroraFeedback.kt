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

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import com.ssilencce.R

/**
 * One user-facing result message. Live UI messages are rendered by [AuroraSnackbarHost]; messages
 * raised while no app activity is visible fall back to a platform toast.
 */
sealed interface FeedbackText {
    data class Plain(
        val text: CharSequence,
    ) : FeedbackText

    data class Resource(
        @StringRes val resId: Int,
        val args: Array<out Any> = emptyArray(),
    ) : FeedbackText
}

internal data class FeedbackMessage(
    val text: FeedbackText,
    val long: Boolean = false,
    @StringRes val actionLabelRes: Int? = null,
    val action: (() -> Unit)? = null,
)

/**
 * App-wide feedback entry point.
 *
 * UI code keeps calling [com.ssilencce.extensions.showToast]; when an app activity is visible the
 * message becomes an Aurora snackbar placed above the mini player and bottom chrome. Services and
 * background callers keep the platform toast because there is no activity window to host a
 * snackbar. The entry point is safe to call from any thread.
 */
object AuroraFeedback {
    @Volatile
    private var toastFallback: ((Context, FeedbackText, Boolean) -> Unit) = fallback@{ context, text, long ->
        val message = text.resolve(context) ?: return@fallback
        Toast
            .makeText(
                context.applicationContext,
                message,
                if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
            ).show()
    }

    fun register(application: Application) {
        FeedbackHostRegistry.register(application)
    }

    fun show(
        text: CharSequence,
        long: Boolean = false,
    ) {
        FeedbackHostRegistry.show(FeedbackMessage(FeedbackText.Plain(text), long))
    }

    fun show(
        @StringRes messageRes: Int,
        vararg args: Any,
        long: Boolean = false,
    ) {
        FeedbackHostRegistry.show(
            FeedbackMessage(FeedbackText.Resource(messageRes, args), long),
        )
    }

    /**
     * Shows a reversible result with an Undo action. The action runs only when the user taps it;
     * row-removal flows that need to know the choice keep their local snackbar host.
     */
    fun showAction(
        @StringRes messageRes: Int,
        vararg args: Any,
        @StringRes actionLabelRes: Int = R.string.undo_action,
        action: () -> Unit,
    ) {
        FeedbackHostRegistry.show(
            FeedbackMessage(
                text = FeedbackText.Resource(messageRes, args),
                long = true,
                actionLabelRes = actionLabelRes,
                action = action,
            ),
        )
    }

    /** Shows a preformatted action result with an explicit action label. */
    fun showAction(
        text: CharSequence,
        @StringRes actionLabelRes: Int,
        action: () -> Unit,
    ) {
        FeedbackHostRegistry.show(
            FeedbackMessage(
                text = FeedbackText.Plain(text),
                long = true,
                actionLabelRes = actionLabelRes,
                action = action,
            ),
        )
    }

    internal fun fallbackToast(
        context: Context,
        text: FeedbackText,
        long: Boolean,
    ) {
        toastFallback(context, text, long)
    }
}

internal fun FeedbackText.resolve(context: Context): CharSequence? =
    when (this) {
        is FeedbackText.Plain -> {
            text
        }

        is FeedbackText.Resource -> {
            runCatching { context.getString(resId, *args) }
                .getOrElse { context.getString(resId) }
        }
    }
