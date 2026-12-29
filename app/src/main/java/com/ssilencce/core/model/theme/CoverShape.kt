package com.ssilencce.core.model.theme

/**
 * Shape of the Now Playing cover and the mini player thumbnail.
 *
 * [Rounded] keeps the existing per-screen corner radius preference, so it is the default and
 * preserves the current look.
 */
enum class CoverShape(
    val preferenceValue: String,
) {
    Square("square"),
    Rounded("rounded"),
    Circle("circle"),
    ;

    companion object {
        const val DEFAULT_KEY = "rounded"

        fun fromPreferenceValue(value: String?): CoverShape = entries.firstOrNull { it.preferenceValue == value } ?: Rounded
    }
}
