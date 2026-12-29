package com.ssilencce.ui.component.preferences.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat
import com.ssilencce.R
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraChoiceOption
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import com.ssilencce.ui.component.compose.container.ChoiceModal

/**
 * Centred choice modal for any preference declared as a [ListPreference]. The selected entry is
 * applied immediately through the preference change listener, exactly like the previous
 * PreferenceDialogFragmentCompat implementation, and the dialog closes.
 */
class SingleSelectionDialog : AuroraModalDialogFragment() {
    private val listPreference: ListPreference
        get() {
            val key = requireArguments().getString(ARG_KEY)

            @Suppress("DEPRECATION")
            val target = targetFragment as? PreferenceFragmentCompat
            return requireNotNull(key?.let { target?.findPreference<ListPreference>(it) }) {
                "ListPreference requires a target PreferenceFragmentCompat and a valid key"
            }
        }

    @Composable
    override fun ModalContent() {
        val preference = listPreference
        val entries = preference.entries?.map { it.toString() }.orEmpty()
        val entryValues = preference.entryValues?.map { it.toString() }.orEmpty()
        val selectedValue = preference.value
        ChoiceModal(
            title =
                preference.title
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.settings_title),
            options =
                entries.mapIndexed { index, label ->
                    AuroraChoiceOption(key = entryValues.getOrNull(index).orEmpty(), label = label)
                },
            selectedKeys = setOfNotNull(selectedValue),
            onDismissRequest = { dismissAllowingStateLoss() },
            dismissLabel = stringResource(R.string.close_action),
            onSelect = { option ->
                if (option.key.isNotEmpty() && preference.callChangeListener(option.key)) {
                    preference.value = option.key
                }
                dismissAllowingStateLoss()
            },
        )
    }

    companion object {
        private const val ARG_KEY = "key"

        fun newInstance(key: String?): SingleSelectionDialog =
            SingleSelectionDialog().withArgs {
                putString(ARG_KEY, key)
            }
    }
}
