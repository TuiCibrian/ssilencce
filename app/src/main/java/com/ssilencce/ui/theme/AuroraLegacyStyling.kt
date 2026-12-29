package com.ssilencce.ui.theme

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.CompoundButtonCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.slider.Slider
import com.ssilencce.R
import com.ssilencce.extensions.dp
import com.ssilencce.extensions.resources.surfaceColor
import com.ssilencce.extensions.resources.withAlpha
import com.ssilencce.util.Preferences
import java.util.WeakHashMap

fun styleAuroraHierarchy(root: View) {
    if (!Preferences.isAuroraAppearance) return
    val surface = root.context.surfaceColor()
    val accent = AuroraAccent.palette(Preferences.accentColor)

    fun visit(view: View) {
        if ((view.background as? ColorDrawable)?.color == surface) view.setBackgroundColor(Color.TRANSPARENT)
        if (accent != null) {
            applyAuroraAccentTint(view, accent)
            if (view is RecyclerView) ensureAuroraAccentChildTint(view)
        }
        when (view) {
            is AppBarLayout -> {
                // No lift-on-scroll container or collapsing scrim: only the floating actions stay.
                styleAuroraAppBar(view)
            }

            is Toolbar -> {
                view.setBackgroundColor(Color.TRANSPARENT)
                view.elevation = 0f
                if (view is MaterialToolbar) {
                    view.isTitleCentered = false
                    view.isSubtitleCentered = false
                }
            }

            is MaterialCardView -> {
                view.setCardBackgroundColor(0x9E060608.toInt())
                view.strokeColor = 0x18FFFFFF
                view.strokeWidth = 1.dp(view.context)
                view.cardElevation = 0f
            }

            is EditText -> {
                if (view.id == R.id.search_view) {
                    val context = view.context
                    // The toolbar search row (field + mic + clear) becomes one pill.
                    val pill = view.parent as? LinearLayout
                    if (pill != null) {
                        pill.background = auroraGlassDrawable(view, 24)
                        pill.clipToOutline = true
                        (pill.layoutParams as? Toolbar.LayoutParams)?.let { params ->
                            params.height = 48.dp(context)
                            params.gravity = Gravity.CENTER_VERTICAL
                            pill.layoutParams = params
                        }
                        view.background = ColorDrawable(Color.TRANSPARENT)
                    } else {
                        view.background = auroraGlassDrawable(view, 24)
                    }
                    view.setTextColor(0xFFEBEBEB.toInt())
                    view.setHintTextColor(0xFFA5A5A5.toInt())
                    view.setPadding(16.dp(context), 0, 12.dp(context), 0)
                    view.textSize = 14f
                    if (pill == null) {
                        view.updateLayoutParams<LinearLayout.LayoutParams> {
                            height = 48.dp(context)
                            gravity = Gravity.CENTER_VERTICAL
                        }
                    }
                    // Leading 20 dp search glyph, matching the shared Compose search pill.
                    val glyph = AppCompatResources.getDrawable(context, R.drawable.ic_search_24dp)
                    glyph?.setBounds(0, 0, 20.dp(context), 20.dp(context))
                    glyph?.setTint(0xFFA5A5A5.toInt())
                    view.setCompoundDrawablesRelative(glyph, null, null, null)
                    view.compoundDrawablePadding = 10.dp(context)
                    // The mic/clear siblings belong to the same search field.
                    val searchRow = view.parent as? ViewGroup
                    listOf(R.id.voiceSearch, R.id.clearText).forEach { id ->
                        searchRow?.findViewById<MaterialButton>(id)?.apply {
                            iconTint = ColorStateList.valueOf(0xFFA5A5A5.toInt())
                            iconSize = 20.dp(context)
                            minimumWidth = 40.dp(context)
                            minimumHeight = 40.dp(context)
                            insetTop = 0
                            insetBottom = 0
                        }
                    }
                }
            }
        }
        if (view is ViewGroup) view.children.forEach(::visit)
    }
    visit(root)
    styleAuroraHeaderScroll(root)
}

fun styleAuroraMediaRow(root: View) {
    if (!Preferences.isAuroraAppearance) return
    val rowHeight = root.layoutParams.height
    if (rowHeight > 0 && rowHeight - root.paddingTop - root.paddingBottom < 48.dp(root.context)) {
        val padding = ((rowHeight - 48.dp(root.context)) / 2).coerceAtLeast(0)
        root.updatePadding(top = padding, bottom = padding)
    }
    root.findViewById<TextView>(R.id.title)?.textSize = if (root.layoutParams.height > 0) 14.5f else 13.5f
    root.findViewById<TextView>(R.id.text)?.textSize = 12.5f
    root.findViewById<TextView>(R.id.time)?.textSize = 12.5f
    root.findViewById<ShapeableImageView>(R.id.image)?.apply {
        if (shapeAppearanceModel.topLeftCornerSize !is RelativeCornerSize) {
            shapeAppearanceModel = shapeAppearanceModel.toBuilder().setAllCornerSizes(6.dp(context).toFloat()).build()
        }
    }
    root.findViewById<MaterialButton>(R.id.menu)?.apply {
        minimumWidth = 48.dp(context)
        minimumHeight = 48.dp(context)
        isFocusable = true
        cornerRadius = 8.dp(context)
        iconSize = 20.dp(context)
        contentDescription = context.getString(R.string.action_more)
    }
}

fun auroraGlassDrawable(
    view: View,
    radius: Int = 12,
): GradientDrawable =
    GradientDrawable().apply {
        setColor(0x9E060608.toInt())
        cornerRadius = radius.dp(view.context).toFloat()
        setStroke(1.dp(view.context), 0x18FFFFFF)
    }

/**
 * Tints the interactive widgets of a legacy View subtree with the Aurora accent. Called from
 * [styleAuroraHierarchy], and for row views that a RecyclerView attaches after the first pass.
 */
private fun applyAuroraAccentTints(
    root: View,
    palette: AuroraAccentPalette,
) {
    fun visit(view: View) {
        applyAuroraAccentTint(view, palette)
        if (view is ViewGroup) view.children.forEach(::visit)
    }
    visit(root)
}

private fun applyAuroraAccentTint(
    view: View,
    palette: AuroraAccentPalette,
) {
    when (view) {
        is MaterialSwitch -> {
            val originals = view.originalTints()
            val thumb = originals.thumb ?: view.thumbTintList?.also { originals.thumb = it }
            thumb?.takeIf { it.isStateful }?.let {
                view.thumbTintList = it.withCheckedColor(palette.onPrimaryArgb)
            }
            val track = originals.track ?: view.trackTintList?.also { originals.track = it }
            track?.takeIf { it.isStateful }?.let {
                view.trackTintList = it.withCheckedColor(palette.primaryArgb)
            }
        }

        // Chip extends CompoundButton, so it must be handled before the generic branch.
        is Chip -> {
            if (view.isCheckable) {
                val originals = view.originalTints()
                val background = originals.background ?: view.chipBackgroundColor?.also { originals.background = it }
                background?.takeIf { it.isStateful }?.let {
                    view.chipBackgroundColor = it.withCheckedColor(palette.secondaryContainerArgb)
                }
                val text = originals.text ?: view.textColors.also { originals.text = it }
                text.takeIf { it.isStateful }?.let {
                    view.setTextColor(it.withCheckedColor(palette.onSecondaryContainerArgb))
                }
                view.checkedIconTint = ColorStateList.valueOf(palette.onSecondaryContainerArgb)
            }
        }

        is CompoundButton -> {
            val originals = view.originalTints()
            val button = originals.button ?: CompoundButtonCompat.getButtonTintList(view)?.also { originals.button = it }
            button?.takeIf { it.isStateful }?.let {
                CompoundButtonCompat.setButtonTintList(view, it.withCheckedColor(palette.primaryArgb))
            }
        }

        // Toggle-group buttons keep their default look unless they are checkable.
        is MaterialButton -> {
            if (view.isCheckable) {
                val originals = view.originalTints()
                val background = originals.background ?: view.backgroundTintList?.also { originals.background = it }
                background?.takeIf { it.isStateful }?.let {
                    view.backgroundTintList = it.withCheckedColor(palette.primaryArgb)
                }
                val text = originals.text ?: view.textColors.also { originals.text = it }
                text.takeIf { it.isStateful }?.let {
                    view.setTextColor(it.withCheckedColor(palette.onPrimaryArgb))
                }
                val icon = originals.icon ?: view.iconTint?.also { originals.icon = it }
                icon?.takeIf { it.isStateful }?.let {
                    view.iconTint = it.withCheckedColor(palette.onPrimaryArgb)
                }
            }
        }

        is SeekBar -> {
            view.progressTintList = ColorStateList.valueOf(palette.primaryArgb)
            view.thumbTintList = ColorStateList.valueOf(palette.primaryArgb)
        }

        is ProgressBar -> {
            view.progressTintList = ColorStateList.valueOf(palette.primaryArgb)
            view.indeterminateTintList = ColorStateList.valueOf(palette.primaryArgb)
        }

        is Slider -> {
            view.thumbTintList = ColorStateList.valueOf(palette.primaryArgb)
            view.trackActiveTintList = ColorStateList.valueOf(palette.primaryArgb)
            view.haloTintList = ColorStateList.valueOf(palette.primaryArgb.withAlpha(.2f))
        }
    }
}

/** Original (pre-accent) tint lists so repeated hierarchy passes stay idempotent. */
private class OriginalTints {
    var thumb: ColorStateList? = null
    var track: ColorStateList? = null
    var background: ColorStateList? = null
    var text: ColorStateList? = null
    var icon: ColorStateList? = null
    var button: ColorStateList? = null
}

private val originalViewTints = WeakHashMap<View, OriginalTints>()

private fun View.originalTints(): OriginalTints = originalViewTints.getOrPut(this) { OriginalTints() }

/**
 * Builds a checked/unchecked selector from an existing state list. Android does not expose the
 * individual states of a [ColorStateList] at compile time, so the unchecked entries reuse its
 * default color and the checked entries get the accent; disabled checked keeps a reduced alpha.
 */
private fun ColorStateList.withCheckedColor(checkedColor: Int): ColorStateList {
    val unchecked = defaultColor
    return ColorStateList(
        arrayOf(
            intArrayOf(android.R.attr.state_enabled, android.R.attr.state_checked),
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(android.R.attr.state_enabled),
            intArrayOf(),
        ),
        intArrayOf(
            checkedColor,
            checkedColor.withAlpha(.5f),
            unchecked,
            unchecked.withAlpha(.5f),
        ),
    )
}

private val accentChildTintViews = WeakHashMap<RecyclerView, Unit>()

/**
 * Legacy preference and list rows are created lazily, after [styleAuroraHierarchy] ran. Tint
 * each attached row so settings switches, seek bars and checkable list items pick up the accent.
 */
private fun ensureAuroraAccentChildTint(view: RecyclerView) {
    if (accentChildTintViews.put(view, Unit) != null) return
    view.addOnChildAttachStateChangeListener(
        object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(child: View) {
                AuroraAccent.palette(Preferences.accentColor)?.let { applyAuroraAccentTints(child, it) }
            }

            override fun onChildViewDetachedFromWindow(child: View) = Unit
        },
    )
}
