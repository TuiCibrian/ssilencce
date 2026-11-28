package com.ssilencce.core.screencast

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * The external display currently hosting the app's screencast presentation.
 *
 * Display ids are transient (they can change across reconnects), so profile associations are keyed
 * by the normalized display name. The transient id is only used when the display has no name.
 */
data class ActiveScreencastDisplay(
    val displayId: Int,
    val name: String,
) {
    val associationKey: String
        get() = keyFor(name, displayId)

    companion object {
        fun keyFor(
            name: String,
            displayId: Int,
        ): String {
            val normalizedName = name.trim().lowercase(Locale.ROOT)
            return if (normalizedName.isNotEmpty()) {
                "display:$normalizedName"
            } else {
                "display-id:$displayId"
            }
        }
    }
}

/**
 * Process-scoped bridge between the screencast presentation and consumers (the equalizer) that
 * must not depend on the player UI package.
 */
class ScreencastDisplayStateHolder {
    private val _activeDisplay = MutableStateFlow<ActiveScreencastDisplay?>(null)
    val activeDisplay: StateFlow<ActiveScreencastDisplay?> = _activeDisplay.asStateFlow()

    fun setActiveDisplay(
        displayId: Int,
        displayName: String,
    ) {
        _activeDisplay.value = ActiveScreencastDisplay(displayId = displayId, name = displayName.trim())
    }

    fun clear() {
        _activeDisplay.value = null
    }
}
