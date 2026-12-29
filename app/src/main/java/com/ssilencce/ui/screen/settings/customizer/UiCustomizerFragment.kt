package com.ssilencce.ui.screen.settings.customizer

import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ssilencce.R
import com.ssilencce.core.model.theme.CoverShape
import com.ssilencce.core.model.theme.UiThemePreset
import com.ssilencce.core.model.theme.UiThemePresetCodec
import com.ssilencce.core.model.theme.UiThemePresetError
import com.ssilencce.core.model.theme.UiThemePresetReadResult
import com.ssilencce.ui.screen.settings.AccentColorDialog
import com.ssilencce.ui.theme.SsilencceTheme
import com.ssilencce.util.ACCENT_COLOR
import com.ssilencce.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Hosts the UC1 Customize UI screen and owns the preset file pickers plus preference side effects.
 */
class UiCustomizerFragment :
    Fragment(),
    SharedPreferences.OnSharedPreferenceChangeListener {
    private var preset by mutableStateOf(UiThemePreset.default())
    private var message by mutableStateOf<UiCustomizerMessage?>(null)

    private val exportLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument(PRESET_MIME_TYPE)) { uri ->
            uri?.let(::exportPreset)
        }

    private val importLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(::importPreset)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preset = Preferences.uiThemePreset()
        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SsilencceTheme {
                    UiCustomizerScreen(
                        values = preset,
                        message = message,
                        onAuroraColorsChange = { colors -> applyPreset(preset.copy(auroraColors = colors)) },
                        onColorStopClick = { stopIndex, color ->
                            ThemeColorPickerDialog.show(this@UiCustomizerFragment, stopIndex, color)
                        },
                        onIntensityChange = { value -> applyPreset(preset.copy(auroraIntensity = value)) },
                        onMotionChange = { value -> applyPreset(preset.copy(auroraMotion = value)) },
                        onAccentClick = { AccentColorDialog().show(childFragmentManager, AccentColorDialog.TAG) },
                        onAmoledChange = { value -> applyPreset(preset.copy(amoledBackground = value)) },
                        onCornerRadiusChange = { value -> applyPreset(preset.copy(cornerRadiusDp = value)) },
                        onCoverShapeChange = { shape: CoverShape ->
                            applyPreset(preset.copy(coverShape = shape.preferenceValue))
                        },
                        onTextScaleChange = { value -> applyPreset(preset.copy(textScale = (value * 100).roundToInt() / 100f)) },
                        onExport = { exportLauncher.launch("my-theme${UiThemePreset.FILE_SUFFIX}") },
                        onImport = { importLauncher.launch(IMPORT_MIME_TYPES) },
                        onReset = {
                            Preferences.resetUiTheme()
                            preset = Preferences.uiThemePreset()
                            message = UiCustomizerMessage(requireContext().getString(R.string.ui_customizer_reset_done), isError = false)
                        },
                        onDismissMessage = { message = null },
                    )
                }
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        childFragmentManager.setFragmentResultListener(ThemeColorPickerDialog.RESULT_KEY, viewLifecycleOwner) { _, result ->
            val stopIndex = result.getInt(ThemeColorPickerDialog.ARG_STOP_INDEX, -1)
            val color = result.getInt(ThemeColorPickerDialog.ARG_COLOR, 0)
            if (stopIndex < 0 || color == 0) return@setFragmentResultListener
            val colors = preset.auroraColors.toMutableList()
            while (colors.size <= stopIndex) colors += colors.last()
            colors[stopIndex] = UiThemePreset.toHexColor(color)
            applyPreset(preset.copy(auroraColors = colors))
        }
    }

    override fun onSharedPreferenceChanged(
        preferences: SharedPreferences,
        key: String?,
    ) {
        if (key == ACCENT_COLOR) {
            preset = Preferences.uiThemePreset()
        }
    }

    override fun onDestroy() {
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroy()
    }

    private fun applyPreset(value: UiThemePreset) {
        preset = value
        Preferences.saveUiThemePreset(value)
    }

    private fun exportPreset(uri: Uri) {
        val appContext = context?.applicationContext ?: return
        val snapshot = Preferences.uiThemePreset()
        viewLifecycleOwner.lifecycleScope.launch {
            val success =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val json = UiThemePresetCodec.encode(snapshot)
                        val stream = appContext.contentResolver.openOutputStream(uri) ?: error("No output stream")
                        stream.bufferedWriter().use { it.write(json) }
                    }.isSuccess
                }
            message =
                if (success) {
                    UiCustomizerMessage(appContext.getString(R.string.ui_customizer_export_done), isError = false)
                } else {
                    UiCustomizerMessage(appContext.getString(R.string.ui_customizer_export_failed), isError = true)
                }
        }
    }

    private fun importPreset(uri: Uri) {
        val appContext = context?.applicationContext ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { readPreset(appContext.contentResolver, uri) }
            when (result) {
                is PresetImport.Success -> {
                    Preferences.saveUiThemePreset(result.preset)
                    preset = Preferences.uiThemePreset()
                    message = UiCustomizerMessage(appContext.getString(R.string.ui_customizer_import_done), isError = false)
                }

                is PresetImport.Invalid -> {
                    val text =
                        if (result.reason == UiThemePresetError.UnsupportedVersion) {
                            appContext.getString(R.string.ui_customizer_import_version)
                        } else {
                            appContext.getString(R.string.ui_customizer_import_invalid)
                        }
                    message = UiCustomizerMessage(text, isError = true)
                }

                PresetImport.Unreadable -> {
                    message = UiCustomizerMessage(appContext.getString(R.string.ui_customizer_import_failed), isError = true)
                }
            }
        }
    }

    private fun readPreset(
        resolver: android.content.ContentResolver,
        uri: Uri,
    ): PresetImport =
        try {
            val text =
                resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return PresetImport.Unreadable
            when (val result = UiThemePresetCodec.read(text)) {
                is UiThemePresetReadResult.Valid -> PresetImport.Success(result.preset)
                is UiThemePresetReadResult.Invalid -> PresetImport.Invalid(result.error)
                UiThemePresetReadResult.Unreadable -> PresetImport.Unreadable
            }
        } catch (_: java.io.IOException) {
            PresetImport.Unreadable
        } catch (_: SecurityException) {
            PresetImport.Unreadable
        }

    private sealed interface PresetImport {
        data class Success(
            val preset: UiThemePreset,
        ) : PresetImport

        data class Invalid(
            val reason: UiThemePresetError,
        ) : PresetImport

        data object Unreadable : PresetImport
    }

    private companion object {
        const val PRESET_MIME_TYPE = "application/json"
        val IMPORT_MIME_TYPES =
            arrayOf(
                PRESET_MIME_TYPE,
                "application/octet-stream",
                "text/plain",
                "*/*",
            )
    }
}
