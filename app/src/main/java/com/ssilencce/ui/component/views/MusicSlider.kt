package com.ssilencce.ui.component.views

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.TypedArray
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.SeekBar
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.withStyledAttributes
import com.google.android.material.slider.Slider
import com.ssilencce.R
import com.ssilencce.extensions.resources.applyColor
import com.ssilencce.util.Preferences
import kotlin.math.abs

/**
 * @author Christians M.A. (mardous)
 */
class MusicSlider
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : FrameLayout(context, attrs, defStyleAttr) {
        private var listener: Listener? = null
        private var internalView: View? = null
        val progressView get() = internalView

        private val seekBar get() = internalView as? SeekBar
        private val slider get() = internalView as? Slider

        private var thumbHeight = -1
        private var trackHeight = -1
        private var useSquiggly: Boolean = false
        private var blockGesture = false
        private var seekStartValue = 0
        private var seekCancelled = false

        private val cancelSeekButton: ImageView =
            AppCompatImageButton(context).apply {
                setImageResource(R.drawable.ic_close_24dp)
                background = AppCompatResources.getDrawable(context, R.drawable.seek_cancel_background)
                imageTintList = ColorStateList.valueOf(Color.WHITE)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                contentDescription = context.getString(R.string.cancel_seek_target)
                visibility = View.GONE
                setOnClickListener { cancelSeek() }
            }

        var touchOnlyOnThumb: Boolean = false
            set(value) {
                if (field == value) return
                field = value
                updateTouchOnlyListener()
            }

        var isTrackingTouch: Boolean = false
            private set

        var currentColor: Int
            set(value) {
                seekBar?.applyColor(value)
                slider?.applyColor(value)
            }
            get() =
                seekBar?.progressTintList?.defaultColor
                    ?: slider?.trackActiveTintList?.defaultColor
                    ?: Color.TRANSPARENT

        var animateSquigglyProgress: Boolean
            get() = (seekBar?.progressDrawable as? SquigglyProgress)?.animate == true
            set(value) {
                (seekBar?.progressDrawable as? SquigglyProgress)?.animate = value
            }

        var valueFrom: Int
            set(valueFrom) {
                seekBar?.min = valueFrom
                slider?.valueFrom = valueFrom.toFloat()
            }
            get() = seekBar?.min ?: slider?.valueFrom?.toInt() ?: 0

        var valueTo: Int
            set(valueTo) {
                seekBar?.max = valueTo
                slider?.valueTo = valueTo.toFloat().coerceAtLeast(1f)
            }
            get() = seekBar?.max ?: slider?.valueTo?.toInt() ?: 0

        var value: Int
            set(value) {
                seekBar?.progress = value
                slider?.let { slider ->
                    slider.value = value.toFloat().coerceIn(slider.valueFrom, slider.valueTo)
                }
            }
            get() = seekBar?.progress ?: slider?.value?.toInt() ?: 0

        init {
            context.withStyledAttributes(attrs, R.styleable.MusicSlider) {
                thumbHeight = getDimensionPixelSize(R.styleable.MusicSlider_musicSliderThumbHeight, -1)
                trackHeight = getDimensionPixelSize(R.styleable.MusicSlider_musicSliderTrackHeight, -1)
                useSquiggly = getBoolean(R.styleable.MusicSlider_squigglyStyle, Preferences.squigglySeekBar)
                inflateSliderView(
                    useSquiggly = useSquiggly,
                    previousState = ProgressViewState.from(this),
                )
            }
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            detachInternalView()
        }

        fun setListener(listener: Listener?) {
            this.listener = listener
        }

        fun setUseSquiggly(useSquiggly: Boolean) {
            if (useSquiggly != this.useSquiggly) {
                val previousState = detachInternalView()
                inflateSliderView(useSquiggly, previousState)
            }
            this.useSquiggly = useSquiggly
        }

        private fun detachInternalView(): ProgressViewState {
            val state = ProgressViewState.from(this)
            removeAllViews()
            slider?.clearOnChangeListeners()
            slider?.clearOnSliderTouchListeners()
            seekBar?.setOnSeekBarChangeListener(null)
            internalView = null
            return state
        }

        private fun inflateSliderView(
            useSquiggly: Boolean,
            previousState: ProgressViewState?,
        ) {
            internalView =
                if (useSquiggly) {
                    LayoutInflater.from(context).inflate(R.layout.music_squiggly_slider, this, false)
                } else {
                    LayoutInflater.from(context).inflate(R.layout.music_progress_slider, this, false)
                }
            (internalView as? Slider)?.let {
                if (thumbHeight != -1) {
                    it.thumbHeight = thumbHeight
                }
                if (trackHeight != -1) {
                    it.trackHeight = trackHeight
                }
            }
            if (previousState != null) {
                this.valueFrom = previousState.min
                this.valueTo = previousState.max
                this.value = previousState.progress
                if (previousState.currentColor != Color.TRANSPARENT) {
                    this.currentColor = previousState.currentColor
                }
            }
            addView(internalView)
            addView(cancelSeekButton, cancelSeekButtonLayoutParams())
            setupInternalListener()
            updateTouchOnlyListener()
        }

        private fun cancelSeekButtonLayoutParams(): LayoutParams {
            val size = (CANCEL_BUTTON_SIZE_DP * resources.displayMetrics.density).toInt()
            val margin = (CANCEL_BUTTON_MARGIN_DP * resources.displayMetrics.density).toInt()
            return LayoutParams(size, size).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                marginStart = margin
            }
        }

        private fun setupInternalListener() {
            seekBar?.setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        seekBar: SeekBar?,
                        progress: Int,
                        fromUser: Boolean,
                    ) {
                        listener?.onProgressChanged(this@MusicSlider, progress, fromUser)
                    }

                    override fun onStartTrackingTouch(seekBar: SeekBar?) {
                        onTrackingStarted()
                        listener?.onStartTrackingTouch(this@MusicSlider)
                    }

                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        onTrackingStopped()
                    }
                },
            )
            slider?.addOnChangeListener { slider, value, fromUser ->
                listener?.onProgressChanged(this, value.toInt(), fromUser)
            }
            slider?.addOnSliderTouchListener(
                object : Slider.OnSliderTouchListener {
                    override fun onStartTrackingTouch(slider: Slider) {
                        onTrackingStarted()
                        listener?.onStartTrackingTouch(this@MusicSlider)
                    }

                    override fun onStopTrackingTouch(slider: Slider) {
                        onTrackingStopped()
                    }
                },
            )
        }

        private fun updateTouchOnlyListener() {
            val view = internalView ?: return
            view.setOnTouchListener(
                if (touchOnlyOnThumb) {
                    View.OnTouchListener { target, event -> handleThumbOnlyTouch(target, event) }
                } else {
                    null
                },
            )
        }

        private fun onTrackingStarted() {
            isTrackingTouch = true
            seekStartValue = value
            seekCancelled = false
            cancelSeekButton.visibility = View.VISIBLE
        }

        private fun onTrackingStopped() {
            isTrackingTouch = false
            cancelSeekButton.visibility = View.GONE
            if (seekCancelled) {
                seekCancelled = false
                return
            }
            listener?.onStopTrackingTouch(this)
        }

        /**
         * Restores the value captured when the drag started. A synthetic cancel event stops the
         * internal widget's tracking without committing a seek.
         */
        private fun cancelSeek() {
            if (!isTrackingTouch) return
            seekCancelled = true
            value = seekStartValue
            cancelSeekButton.visibility = View.GONE
            dispatchCancelToInternalView()
            isTrackingTouch = false
            seekCancelled = false
            listener?.onSeekCancelled(this)
        }

        private fun dispatchCancelToInternalView() {
            val view = internalView ?: return
            view.setOnTouchListener(null)
            val event =
                MotionEvent.obtain(
                    android.os.SystemClock.uptimeMillis(),
                    android.os.SystemClock.uptimeMillis(),
                    MotionEvent.ACTION_CANCEL,
                    0f,
                    0f,
                    0,
                )
            view.dispatchTouchEvent(event)
            event.recycle()
            updateTouchOnlyListener()
        }

        private fun handleThumbOnlyTouch(
            view: View,
            event: MotionEvent,
        ): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    blockGesture = !isThumbHit(view, event.x)
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL,
                -> {
                    val blocked = blockGesture
                    blockGesture = false
                    return blocked
                }
            }
            return blockGesture
        }

        private fun isThumbHit(
            view: View,
            x: Float,
        ): Boolean {
            val range = (valueTo - valueFrom).coerceAtLeast(1)
            val fraction = ((value - valueFrom).toFloat() / range).coerceIn(0f, 1f)
            val thumbWidth = seekBar?.thumb?.intrinsicWidth?.toFloat() ?: 0f
            val available = (view.width - view.paddingLeft - view.paddingRight - thumbWidth).coerceAtLeast(1f)
            val center = view.paddingLeft + available * fraction + thumbWidth / 2f
            val hitRadius = HIT_RADIUS_DP * resources.displayMetrics.density
            return abs(x - center) <= hitRadius
        }

        interface Listener {
            fun onProgressChanged(
                slider: MusicSlider,
                progress: Int,
                fromUser: Boolean,
            )

            fun onStartTrackingTouch(slider: MusicSlider)

            fun onStopTrackingTouch(slider: MusicSlider)

            fun onSeekCancelled(slider: MusicSlider) {}
        }

        private class ProgressViewState(
            val max: Int,
            val min: Int,
            val progress: Int,
            val currentColor: Int = Color.TRANSPARENT,
        ) {
            companion object {
                fun from(slider: MusicSlider) =
                    ProgressViewState(
                        max = slider.valueTo,
                        min = slider.valueFrom,
                        progress = slider.value,
                        currentColor = slider.currentColor,
                    )

                fun from(a: TypedArray) =
                    ProgressViewState(
                        max = a.getInt(R.styleable.MusicSlider_android_max, 100),
                        min = a.getInt(R.styleable.MusicSlider_android_min, 0),
                        progress = a.getInt(R.styleable.MusicSlider_android_progress, 0),
                    )
            }
        }

        private companion object {
            const val HIT_RADIUS_DP = 24f
            const val CANCEL_BUTTON_SIZE_DP = 48f
            const val CANCEL_BUTTON_MARGIN_DP = 4f
        }
    }
