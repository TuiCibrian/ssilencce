/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ssilencce.ui.dialogs

import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.os.Parcelable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.extensions.extraNotNull
import com.ssilencce.extensions.withArgs
import com.ssilencce.ui.component.compose.container.AuroraChoiceRow
import com.ssilencce.ui.component.compose.container.AuroraModalButtonRow
import com.ssilencce.ui.component.compose.container.AuroraSheetDialogFragment
import com.ssilencce.ui.component.compose.container.AuroraSheetHeader
import com.ssilencce.ui.component.compose.container.AuroraSheetSurface
import kotlinx.parcelize.Parcelize
import kotlin.properties.Delegates

typealias MultiCheckCallback2 = (DialogInterface, List<Int>, List<String>) -> Boolean

/**
 * Multi-select list hosted in the shared Aurora sheet. Rows use the shared checkbox style and the
 * caller still receives the checked positions and labels when the primary button is pressed.
 */
@OptIn(ExperimentalMaterial3Api::class)
open class MultiCheckDialog : AuroraSheetDialogFragment() {
    private val extraConfig: MultiCheckConfig by extraNotNull(EXTRA_MULTI_CHECK_CONFIG)

    private var callback: MultiCheckCallback2? = null

    @Composable
    override fun SheetContent() {
        val config = extraConfig
        val checkedPositions =
            rememberSaveable(
                saver =
                    listSaver<SnapshotStateList<Int>, Int>(
                        save = { positions -> positions.toList() },
                        restore = { positions -> positions.toMutableStateList() },
                    ),
            ) {
                mutableListOf<Int>().toMutableStateList()
            }
        AuroraSheetSurface {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
                AuroraSheetHeader(title = config.title, onBack = null)
                if (!config.message.isNullOrBlank()) {
                    Text(
                        text = config.message.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                ) {
                    itemsIndexed(config.items) { index, item ->
                        AuroraChoiceRow(
                            label = item,
                            selected = checkedPositions.contains(index),
                            multiSelect = true,
                            onClick = {
                                if (checkedPositions.contains(index)) {
                                    checkedPositions.remove(index)
                                } else {
                                    checkedPositions.add(index)
                                }
                            },
                        )
                    }
                }
                AuroraModalButtonRow(
                    dismissLabel = stringResource(android.R.string.cancel),
                    confirmLabel = config.positiveText,
                    onDismiss = { dismissAllowingStateLoss() },
                    onConfirm = { submit(checkedPositions, config) },
                )
            }
        }
    }

    private fun submit(
        checkedPositions: List<Int>,
        config: MultiCheckConfig,
    ) {
        val checkedItems =
            config.items.filterIndexed { index, _ ->
                checkedPositions.contains(index)
            }
        val dialog = dialog ?: return
        if (processMultiCheck(dialog, checkedPositions, checkedItems)) {
            dismissAllowingStateLoss()
        }
    }

    protected open fun processMultiCheck(
        dialog: DialogInterface,
        whichPos: List<Int>,
        whichItems: List<String>,
    ) = callback?.invoke(dialog, whichPos, whichItems) == true

    @Parcelize
    class MultiCheckConfig internal constructor(
        val title: String,
        val positiveText: String,
        val message: String? = null,
        val items: List<String>,
    ) : Parcelable

    class Builder(
        private val context: Context,
    ) {
        private var title: String? = null
        private var message: String? = null
        private var positiveText: String? = null
        private var items: List<String> by Delegates.notNull()

        fun title(title: Int) = title(context.getString(title))

        fun title(title: String) = apply { this.title = title }

        fun message(message: Int) = message(context.getString(message))

        fun message(message: String) = apply { this.message = message }

        fun positiveText(positiveRes: Int) = positiveText(context.getString(positiveRes))

        fun positiveText(positiveText: String) = apply { this.positiveText = positiveText }

        fun items(items: List<String>) = apply { this.items = items }

        fun items(items: Array<String>) = apply { this.items = items.toList() }

        fun createConfig(): MultiCheckConfig {
            checkNotNull(title)
            if (positiveText.isNullOrEmpty()) {
                positiveText = context.getString(android.R.string.ok)
            }
            if (items.isEmpty()) {
                throw IllegalArgumentException("Items cannot be empty")
            }
            return MultiCheckConfig(
                title = title!!,
                positiveText = positiveText!!,
                message = message,
                items = items,
            )
        }

        fun createDialog(callback: MultiCheckCallback2): MultiCheckDialog =
            MultiCheckDialog()
                .withArgs {
                    putParcelable(EXTRA_MULTI_CHECK_CONFIG, createConfig())
                }.apply {
                    this.callback = callback
                }
    }

    companion object {
        private const val EXTRA_MULTI_CHECK_CONFIG = "extra_multi_check_config"
    }
}
