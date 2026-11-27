package com.ssilencce.ui.screen.settings

import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.preference.Preference
import com.ssilencce.R
import com.ssilencce.extensions.showToast
import com.ssilencce.util.oem.PowerManagementGuide
import com.ssilencce.util.oem.WriteSettingsGuide

/**
 * Explains how to keep background playback alive on OEM skins with aggressive battery managers.
 */
class BatteryGuideFragment : PreferenceScreenFragment() {
    private var family = PowerManagementGuide.OemFamily.Generic

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.preferences_screen_battery)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        bindGuide()
    }

    override fun onResume() {
        super.onResume()
        updateSystemAccessStatus()
    }

    private fun bindGuide() {
        val context = requireContext()
        family = PowerManagementGuide.detect()
        val familyLabel = getString(family.displayNameRes)

        findPreference<Preference>(PowerManagementGuide.KEY_BATTERY_OPTIMIZATION)?.apply {
            setOnPreferenceClickListener {
                if (!PowerManagementGuide.openBatteryOptimizationSettings(context)) {
                    context.showToast(R.string.battery_guide_battery_settings_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_BACKGROUND_GUIDE)?.apply {
            setOnPreferenceClickListener {
                if (!PowerManagementGuide.openBackgroundActivitySettings(context)) {
                    context.showToast(R.string.battery_background_guide_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_BACKGROUND_STEPS)?.apply {
            summary = getString(R.string.battery_background_steps)
            isSelectable = false
        }

        findPreference<Preference>(PowerManagementGuide.KEY_WRITE_SETTINGS)?.apply {
            setOnPreferenceClickListener {
                if (!WriteSettingsGuide.openWriteSettingsSettings(context)) {
                    context.showToast(R.string.write_settings_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_SOUND_SETTINGS)?.apply {
            setOnPreferenceClickListener {
                if (!WriteSettingsGuide.openSoundSettings(context)) {
                    context.showToast(R.string.system_sound_settings_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_STEPS)?.apply {
            title =
                if (family == PowerManagementGuide.OemFamily.Generic) {
                    getString(R.string.battery_guide_steps_title_generic)
                } else {
                    getString(R.string.battery_guide_steps_title, familyLabel)
                }
            summary = PowerManagementGuide.steps(context, family).joinToString("\n")
            isSelectable = false
        }

        findPreference<Preference>(PowerManagementGuide.KEY_AUTO_START)?.apply {
            isVisible = PowerManagementGuide.hasAutoStartSettings(family)
            setOnPreferenceClickListener {
                if (!PowerManagementGuide.openAutoStartSettings(context, family)) {
                    context.showToast(R.string.battery_guide_autostart_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_MIUI_SHORTCUTS)?.apply {
            isVisible = family == PowerManagementGuide.OemFamily.Xiaomi
            setOnPreferenceClickListener {
                if (!PowerManagementGuide.openShortcutPermissionSettings(context)) {
                    context.showToast(R.string.battery_guide_shortcuts_unavailable)
                }
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_APP_SETTINGS)?.apply {
            setOnPreferenceClickListener {
                PowerManagementGuide.openAppDetails(context)
                true
            }
        }

        findPreference<Preference>(PowerManagementGuide.KEY_REFRESH_STATUS)?.apply {
            setOnPreferenceClickListener {
                updateSystemAccessStatus()
                true
            }
        }

        updateSystemAccessStatus()
    }

    private fun updateSystemAccessStatus() {
        val context = requireContext()
        val ignoring = PowerManagementGuide.isIgnoringBatteryOptimizations(context)
        findPreference<Preference>(PowerManagementGuide.KEY_BATTERY_OPTIMIZATION)?.summary =
            getString(
                if (ignoring) {
                    R.string.battery_optimization_ignored
                } else {
                    R.string.battery_optimization_restricted
                },
            )
        findPreference<Preference>(PowerManagementGuide.KEY_BATTERY_OPTIMIZATION_NOTE)?.summary =
            getString(
                when {
                    ignoring -> {
                        R.string.battery_optimization_note_ignored
                    }

                    PowerManagementGuide.canRequestBatteryOptimizationExemption(context) -> {
                        R.string.battery_optimization_note_direct
                    }

                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM -> {
                        R.string.battery_optimization_note_android15
                    }

                    else -> {
                        R.string.battery_optimization_note_list
                    }
                },
            )

        val restricted = PowerManagementGuide.isBackgroundRestricted(context)
        val bucket =
            getString(
                PowerManagementGuide.appStandbyBucketNameRes(
                    PowerManagementGuide.appStandbyBucket(context),
                ),
            )
        findPreference<Preference>(PowerManagementGuide.KEY_BACKGROUND_STATUS)?.summary =
            buildString {
                append(
                    getString(
                        if (restricted) {
                            R.string.battery_background_status_restricted
                        } else {
                            R.string.battery_background_status_allowed
                        },
                    ),
                )
                append('\n')
                append(getString(R.string.battery_background_status_bucket, bucket))
            }

        findPreference<Preference>(PowerManagementGuide.KEY_WRITE_SETTINGS)?.summary =
            getString(
                if (WriteSettingsGuide.canWriteSettings(context)) {
                    R.string.write_settings_granted
                } else {
                    R.string.write_settings_denied
                },
            )
    }
}
