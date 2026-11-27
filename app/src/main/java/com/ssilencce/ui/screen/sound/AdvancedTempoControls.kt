package com.ssilencce.ui.screen.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.equalizer.TempoFormat

/**
 * Exact speed entry for the advanced tempo mode: up to four decimal places plus 0.001x steps.
 * Invalid input stays editable and shows an inline range hint instead of committing.
 */
@Composable
fun AdvancedTempoControls(
    speed: Float,
    speedRange: ClosedFloatingPointRange<Float>,
    onSpeedCommitted: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember(speed) { mutableStateOf(TempoFormat.format(speed, TempoFormat.ADVANCED_DECIMALS)) }
    var isError by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }

    val errorText =
        stringResource(
            R.string.tempo_speed_error,
            TempoFormat.format(speedRange.start, TempoFormat.SIMPLE_DECIMALS),
            TempoFormat.format(speedRange.endInclusive, TempoFormat.SIMPLE_DECIMALS),
        )
    val decreaseDescription = stringResource(R.string.tempo_decrease_speed)
    val increaseDescription = stringResource(R.string.tempo_increase_speed)
    val decreaseSymbol = stringResource(R.string.tempo_step_decrease_symbol)
    val increaseSymbol = stringResource(R.string.tempo_step_increase_symbol)
    val speedSuffix = stringResource(R.string.tempo_speed_suffix)
    val fineStepText = stringResource(R.string.tempo_fine_step, TempoFormat.format(TempoFormat.ADVANCED_STEP, 3))

    fun commit() {
        val parsed = TempoFormat.parse(text, speedRange, TempoFormat.ADVANCED_DECIMALS)
        if (parsed == null) {
            isError = true
        } else {
            isError = false
            text = TempoFormat.format(parsed, TempoFormat.ADVANCED_DECIMALS)
            onSpeedCommitted(parsed)
        }
    }

    fun adjust(direction: Int) {
        val base = TempoFormat.parse(text, speedRange, TempoFormat.ADVANCED_DECIMALS) ?: speed
        val adjusted =
            TempoFormat
                .round(base + direction * TempoFormat.ADVANCED_STEP, TempoFormat.ADVANCED_DECIMALS)
                .coerceIn(speedRange.start, speedRange.endInclusive)
        text = TempoFormat.format(adjusted, TempoFormat.ADVANCED_DECIMALS)
        isError = false
        onSpeedCommitted(adjusted)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedIconButton(
                onClick = { adjust(-1) },
                enabled = speed > speedRange.start,
                modifier =
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = decreaseDescription },
            ) {
                Text(decreaseSymbol, style = MaterialTheme.typography.titleLarge)
            }
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    if (input.length <= 8 && input.all { it.isDigit() || it == '.' || it == ',' }) {
                        text = input
                        isError = false
                    }
                },
                label = { Text(stringResource(R.string.tempo_speed_input_label)) },
                suffix = { Text(speedSuffix) },
                isError = isError,
                supportingText =
                    if (isError) {
                        { Text(errorText) }
                    } else {
                        null
                    },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier =
                    Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            if (hadFocus && !state.isFocused) commit()
                            hadFocus = state.isFocused
                        },
            )
            OutlinedIconButton(
                onClick = { adjust(1) },
                enabled = speed < speedRange.endInclusive,
                modifier =
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = increaseDescription },
            ) {
                Text(increaseSymbol, style = MaterialTheme.typography.titleLarge)
            }
        }
        Text(
            text = fineStepText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
