package com.ssilencce.core.model.equalizer

import android.content.Context
import com.ssilencce.R
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.extensions.utilities.DEFAULT_INFO_DELIMITER
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EqProfile(
    @SerialName("name")
    val name: String,
    @SerialName("levels")
    val levels: FloatArray,
    @SerialName("associations")
    val associations: Set<AudioDeviceType> = emptySet(),
    @SerialName("device_keys")
    val associatedDeviceKeys: Set<String> = emptySet(),
    @SerialName("display_keys")
    val associatedDisplayKeys: Set<String> = emptySet(),
    val isCustom: Boolean = false,
    val isAutoEq: Boolean = false,
) {
    val isValid: Boolean
        get() = name.isNotBlank() && levels.isNotEmpty()

    val numberOfBands: Int
        get() = levels.size

    fun getName(context: Context): String {
        if (isCustom && name == CUSTOM_PRESET_NAME) {
            return context.getString(R.string.custom)
        }
        return name
    }

    fun getDescription(context: Context): String {
        val description = mutableListOf(context.getString(R.string.graphic_eq_band_count, numberOfBands))
        if (isAutoEq) {
            description.add(context.getString(R.string.autoeq_label))
        }
        if (isCustom && name != CUSTOM_PRESET_NAME) {
            description.add(context.getString(R.string.custom))
        }
        return description.joinToString(DEFAULT_INFO_DELIMITER)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EqProfile

        if (name != other.name) return false
        if (!levels.contentEquals(other.levels)) return false
        if (associations != other.associations) return false
        if (associatedDeviceKeys != other.associatedDeviceKeys) return false
        if (associatedDisplayKeys != other.associatedDisplayKeys) return false
        if (isCustom != other.isCustom) return false

        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + levels.contentHashCode()
        result = 31 * result + associations.hashCode()
        result = 31 * result + associatedDeviceKeys.hashCode()
        result = 31 * result + associatedDisplayKeys.hashCode()
        result = 31 * result + isCustom.hashCode()
        return result
    }

    companion object {
        const val CUSTOM_PRESET_NAME = "Custom"
    }
}
