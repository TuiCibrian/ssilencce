package com.ssilencce.ui.theme

import android.util.TypedValue
import android.view.View
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.Shapeable
import com.ssilencce.core.model.theme.CoverShape

/**
 * Applies the Customize UI cover shape to a Material shapeable view. [Rounded] uses the existing
 * per-screen cover radius, which keeps that shape pixel-identical to the pre-customizer app.
 */
fun Shapeable.applyCoverShape(
    shape: CoverShape,
    roundedRadiusDp: Float,
) {
    val view = this as? View ?: return
    val model = shapeAppearanceModel.toBuilder()
    when (shape) {
        CoverShape.Square -> {
            model.setAllCornerSizes(0f)
        }

        CoverShape.Rounded -> {
            val radiusPx =
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    roundedRadiusDp,
                    view.resources.displayMetrics,
                )
            model.setAllCornerSizes(radiusPx)
        }

        CoverShape.Circle -> {
            model.setAllCornerSizes(RelativeCornerSize(0.5f))
        }
    }
    shapeAppearanceModel = model.build()
}
