/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.core.model.equalizer

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Formatting and validation rules for global and per-song playback speed values. */
object TempoFormat {
    const val SIMPLE_DECIMALS = 2
    const val ADVANCED_DECIMALS = 4
    const val ADVANCED_STEP = 0.001f

    fun format(
        value: Float,
        decimals: Int,
    ): String = String.format(Locale.US, "%.${decimals}f", value).trimEnd('0').trimEnd('.')

    fun withSuffix(
        value: Float,
        decimals: Int,
    ): String = "${format(value, decimals)}x"

    fun round(
        value: Float,
        decimals: Int,
    ): Float = BigDecimal(value.toString()).setScale(decimals, RoundingMode.HALF_UP).toFloat()

    /** Returns a rounded, in-range value or null when [input] is not a valid speed. */
    fun parse(
        input: String,
        range: ClosedFloatingPointRange<Float>,
        decimals: Int,
    ): Float? {
        val parsed =
            input
                .trim()
                .replace(',', '.')
                .removeSuffix("x")
                .toFloatOrNull() ?: return null
        if (parsed !in range) return null
        return round(parsed, decimals)
    }
}
