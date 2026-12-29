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

package com.ssilencce.ui.component.views

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.ssilencce.R
import com.ssilencce.extensions.dp

/**
 * Shared View/XML empty state: tonal circular glyph, title, optional summary and optional primary
 * action. It mirrors `AuroraEmptyState` (Compose) so RecyclerView lists and Compose lists show the
 * same empty language.
 */
class AuroraEmptyStateView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : LinearLayout(context, attrs, defStyleAttr) {
        private val iconView = ImageView(context)
        private val iconContainer =
            FrameLayout(context).apply {
                background =
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(
                            MaterialColors.getColor(
                                this@AuroraEmptyStateView,
                                com.google.android.material.R.attr.colorSurfaceContainerHigh,
                            ),
                        )
                    }
                // A plain ViewGroup.LayoutParams is interpreted by FrameLayout as TOP|START, so
                // the glyph painter drifted to the top-left of the tonal circle. Use the frame's
                // own params (with an explicit centre gravity) so the glyph is centred on both axes.
                addView(
                    iconView,
                    FrameLayout.LayoutParams(32.dp(context), 32.dp(context), Gravity.CENTER),
                )
            }
        private val titleView =
            TextView(context).apply {
                gravity = Gravity.CENTER
                setTextColor(
                    MaterialColors.getColor(
                        this@AuroraEmptyStateView,
                        com.google.android.material.R.attr.colorOnSurface,
                    ),
                )
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f)
                maxLines = 2
            }
        private val messageView =
            TextView(context).apply {
                gravity = Gravity.CENTER
                setTextColor(
                    MaterialColors.getColor(
                        this@AuroraEmptyStateView,
                        com.google.android.material.R.attr.colorOnSurfaceVariant,
                    ),
                )
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                isVisible = false
            }
        private val actionView =
            MaterialButton(context, null, com.google.android.material.R.attr.materialButtonStyle).apply {
                isVisible = false
            }

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(context), 16.dp(context), 24.dp(context), 16.dp(context))
            addView(iconContainer, LayoutParams(72.dp(context), 72.dp(context)))
            addView(
                titleView,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 14.dp(context)
                    gravity = Gravity.CENTER_HORIZONTAL
                },
            )
            addView(
                messageView,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 4.dp(context)
                    gravity = Gravity.CENTER_HORIZONTAL
                },
            )
            addView(
                actionView,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 16.dp(context)
                    gravity = Gravity.CENTER_HORIZONTAL
                },
            )
            iconView.setColorFilter(
                MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorOnSurfaceVariant,
                ),
            )
            setIcon(R.drawable.ic_music_note_24dp)
            setTitle(R.string.empty_label)
            val array = context.obtainStyledAttributes(attrs, R.styleable.AuroraEmptyStateView)
            try {
                array
                    .getResourceId(R.styleable.AuroraEmptyStateView_emptyIcon, R.drawable.ic_music_note_24dp)
                    .takeIf { it != 0 }
                    ?.let(::setIcon)
                array
                    .getString(R.styleable.AuroraEmptyStateView_emptyTitle)
                    ?.takeIf { it.isNotBlank() }
                    ?.let(::setTitle)
            } finally {
                array.recycle()
            }
        }

        fun setIcon(
            @DrawableRes iconRes: Int,
        ) {
            iconView.setImageResource(iconRes)
        }

        fun setTitle(
            @StringRes titleRes: Int,
        ) {
            titleView.setText(titleRes)
        }

        fun setTitle(title: CharSequence?) {
            titleView.text = title
        }

        /** Source-compatible alias for the old TextView-based empty labels. */
        fun setText(
            @StringRes titleRes: Int,
        ) = setTitle(titleRes)

        /** Source-compatible alias for the old TextView-based empty labels. */
        fun setText(title: CharSequence?) = setTitle(title)

        fun setMessage(
            @StringRes messageRes: Int,
        ) {
            messageView.setText(messageRes)
            messageView.isVisible = true
        }

        fun setMessage(message: CharSequence?) {
            messageView.text = message
            messageView.isVisible = !message.isNullOrBlank()
        }

        fun setAction(
            @StringRes labelRes: Int,
            onClick: () -> Unit,
        ) {
            actionView.setText(labelRes)
            actionView.isVisible = true
            actionView.setOnClickListener { onClick() }
        }

        fun hideAction() {
            actionView.isVisible = false
            actionView.setOnClickListener(null)
        }
    }
