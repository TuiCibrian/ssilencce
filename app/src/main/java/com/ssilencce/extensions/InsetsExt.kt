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

package com.ssilencce.extensions

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LAYOUT_DIRECTION_RTL
import android.view.ViewGroup.MarginLayoutParams
import android.widget.Button
import android.widget.ImageView
import androidx.core.view.NestedScrollingChild3
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.marginBottom
import androidx.core.view.marginEnd
import androidx.core.view.marginStart
import androidx.core.view.marginTop
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.google.android.material.floatingactionbutton.FloatingActionButton

fun WindowInsetsCompat?.getBottomInsets(context: Context): Int =
    this?.getInsets(Type.systemBars())?.bottom
        ?: context.getNavigationBarHeight()

typealias InsetsConsumer = (View, WindowInsetsCompat) -> Unit

private fun View.isMarginRequired() = this is FloatingActionButton || this is Button || this is ImageView

fun View.applyScrollableContentInsets(
    scrollView: NestedScrollingChild3,
    ime: Boolean = false,
    addedPadding: Int = 0,
    consumer: InsetsConsumer? = null,
) {
    applyHorizontalWindowInsets()
    if (scrollView is ViewGroup) {
        scrollView.applyBottomWindowInsets(
            ime = ime,
            addedSpace = Space.bottom(addedPadding),
            consumer = consumer,
        )
    }
}

fun View.applyHorizontalWindowInsets(
    left: Boolean = true,
    right: Boolean = true,
    ime: Boolean = false,
    padding: Boolean = !isMarginRequired(),
    addedSpace: Space = Space(),
    consumer: InsetsConsumer? = null,
) = applyWindowInsets(
    left = left,
    right = right,
    ime = ime,
    padding = padding,
    addedSpace = addedSpace,
    consumer = consumer,
)

fun View.applyBottomWindowInsets(
    ime: Boolean = false,
    padding: Boolean = !isMarginRequired(),
    addedSpace: Space = Space(),
    consumer: InsetsConsumer? = null,
) = applyWindowInsets(
    bottom = true,
    ime = ime,
    padding = padding,
    addedSpace = addedSpace,
    consumer = consumer,
)

/**
 * Bottom padding for a scroll container on an edge-to-edge screen. While the IME is visible the
 * focused child is scrolled above the keyboard, because the window itself is not resized.
 */
fun View.applyImeScrollableInsets() {
    val basePadding = paddingBottom
    var lastIme = 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val system = insets.getInsets(Type.systemBars() or Type.displayCutout()).bottom
        val ime = insets.getInsets(Type.ime()).bottom
        val bottomInset = maxOf(system, ime)
        view.updatePadding(bottom = basePadding + bottomInset)
        if (ime > 0 && ime != lastIme) {
            lastIme = ime
            view.post {
                val focused = view.findFocus() ?: return@post
                val scrollView = view as? androidx.core.widget.NestedScrollView ?: return@post
                val rect = android.graphics.Rect()
                focused.getDrawingRect(rect)
                scrollView.offsetDescendantRectToMyCoords(focused, rect)
                val overflow = rect.bottom - (view.height - bottomInset) + 16.dp(view.resources)
                if (overflow > 0) scrollView.smoothScrollBy(0, overflow)
            }
        } else if (ime == 0) {
            lastIme = 0
        }
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

fun View.applyWindowInsets(
    top: Boolean = false,
    left: Boolean = false,
    right: Boolean = false,
    bottom: Boolean = false,
    ime: Boolean = false,
    padding: Boolean = !isMarginRequired(),
    addedSpace: Space = Space(),
    consumer: InsetsConsumer? = null,
) {
    // Capture the view's own spacing once; every inset dispatch recomputes the same base plus
    // the current insets, so IME/rotation changes update the layout without accumulating space.
    val baseSpace = currentSpace(padding)
    val resolvedAddedSpace = addedSpace.resolve(this)
    ViewCompat.setOnApplyWindowInsetsListener(this) { v: View, insets: WindowInsetsCompat ->
        val mask = Type.systemBars() or Type.displayCutout() or if (ime) Type.ime() else 0
        val i = insets.getInsets(mask)
        val start = if (layoutDirection == LAYOUT_DIRECTION_RTL) i.right else i.left
        val end = if (layoutDirection == LAYOUT_DIRECTION_RTL) i.left else i.right
        if (!padding) {
            if (v.layoutParams is MarginLayoutParams) {
                v.updateLayoutParams<MarginLayoutParams> {
                    marginStart = (if (left) start else 0) + baseSpace.left + resolvedAddedSpace.left
                    topMargin = (if (top) i.top else 0) + baseSpace.top + resolvedAddedSpace.top
                    marginEnd = (if (right) end else 0) + baseSpace.right + resolvedAddedSpace.right
                    bottomMargin = (if (bottom) i.bottom else 0) + baseSpace.bottom + resolvedAddedSpace.bottom
                }
            }
        } else {
            v.setPaddingRelative(
                (if (left) start else 0) + baseSpace.left + resolvedAddedSpace.left,
                (if (top) i.top else 0) + baseSpace.top + resolvedAddedSpace.top,
                (if (right) end else 0) + baseSpace.right + resolvedAddedSpace.right,
                (if (bottom) i.bottom else 0) + baseSpace.bottom + resolvedAddedSpace.bottom,
            )
        }
        consumer?.invoke(v, insets)
        insets
    }
}

private fun View.currentSpace(padding: Boolean): Space {
    val currentValues =
        when {
            padding -> Space.viewPadding()
            else -> Space.viewMargin()
        }
    return currentValues.resolve(this)
}

class Space internal constructor(
    val top: Int = 0,
    val bottom: Int = 0,
    val left: Int = 0,
    val right: Int = 0,
) {
    fun resolve(view: View): Space {
        val definedTop =
            when (top) {
                USE_VIEW_MARGIN -> view.marginTop
                USE_VIEW_PADDING -> view.paddingTop
                else -> top
            }
        val definedBottom =
            when (bottom) {
                USE_VIEW_MARGIN -> view.marginBottom
                USE_VIEW_PADDING -> view.paddingBottom
                else -> bottom
            }
        val definedLeft =
            when (left) {
                USE_VIEW_MARGIN -> view.marginStart
                USE_VIEW_PADDING -> view.paddingStart
                else -> left
            }
        val definedRight =
            when (right) {
                USE_VIEW_MARGIN -> view.marginEnd
                USE_VIEW_PADDING -> view.paddingEnd
                else -> right
            }
        return Space(definedTop, definedBottom, definedLeft, definedRight)
    }

    override fun toString(): String = "Space{top=$top, left=$left, right=$right, bottom=$bottom}"

    companion object {
        private const val USE_VIEW_MARGIN = Int.MIN_VALUE
        private const val USE_VIEW_PADDING = USE_VIEW_MARGIN + 1

        fun viewMargin(
            top: Int = USE_VIEW_MARGIN,
            bottom: Int = USE_VIEW_MARGIN,
            left: Int = USE_VIEW_MARGIN,
            right: Int = USE_VIEW_MARGIN,
        ) = Space(top, bottom, left, right)

        fun viewPadding(
            top: Int = USE_VIEW_PADDING,
            bottom: Int = USE_VIEW_PADDING,
            left: Int = USE_VIEW_PADDING,
            right: Int = USE_VIEW_PADDING,
        ) = Space(top, bottom, left, right)

        fun horizontal(margin: Int) = Space(left = margin, right = margin)

        fun vertical(margin: Int) = Space(top = margin, bottom = margin)

        fun top(margin: Int) = Space(top = margin)

        fun left(margin: Int) = Space(left = margin)

        fun right(margin: Int) = Space(right = margin)

        fun bottom(margin: Int) = Space(bottom = margin)
    }
}
