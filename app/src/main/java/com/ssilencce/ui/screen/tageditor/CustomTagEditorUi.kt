package com.ssilencce.ui.screen.tageditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.core.model.tag.CustomTagOperation
import com.ssilencce.core.model.tag.CustomTagRules
import com.ssilencce.core.model.tag.CustomTagValidationError
import com.ssilencce.core.model.tag.CustomTagValue

fun CustomTagValidationError.isNameError(): Boolean =
    this == CustomTagValidationError.NAME_REQUIRED ||
        this == CustomTagValidationError.NAME_TOO_LONG ||
        this == CustomTagValidationError.NAME_INVALID ||
        this == CustomTagValidationError.NAME_RESERVED ||
        this == CustomTagValidationError.NAME_DUPLICATE

/** One editable custom tag row in the single-song tag editor. */
data class SingleCustomTagRow(
    val id: Long,
    val originalName: String? = null,
    val originalValues: List<String>? = null,
    val name: String,
    val value: String,
    val removed: Boolean = false,
)

fun singleCustomTagRowsFrom(tags: List<CustomTagValue>): List<SingleCustomTagRow> =
    tags.mapIndexed { index, tag ->
        SingleCustomTagRow(
            id = index + 1L,
            originalName = tag.name,
            originalValues = tag.values,
            name = tag.name,
            value = tag.values.joinToString(CustomTagRules.DISPLAY_VALUE_SEPARATOR),
        )
    }

private fun SingleCustomTagRow.originalDisplay(): String = originalValues?.joinToString(CustomTagRules.DISPLAY_VALUE_SEPARATOR).orEmpty()

private fun SingleCustomTagRow.isUntouchedExisting(): Boolean =
    originalName != null &&
        !removed &&
        CustomTagRules.normalizeName(name) == CustomTagRules.normalizeName(originalName) &&
        value == originalDisplay()

fun validateSingleCustomTagRows(rows: List<SingleCustomTagRow>): Map<Long, CustomTagValidationError> {
    val errors = LinkedHashMap<Long, CustomTagValidationError>()
    val seen = HashMap<String, Long>()
    for (row in rows) {
        if (row.removed) continue
        val untouched = row.isUntouchedExisting()
        val normalized = CustomTagRules.normalizeName(row.name)
        if (!untouched) {
            CustomTagRules.nameError(row.name)?.let { errors[row.id] = it }
        }
        if (normalized.isNotEmpty()) {
            if (seen.containsKey(normalized)) {
                if (row.id !in errors) errors[row.id] = CustomTagValidationError.NAME_DUPLICATE
            } else {
                seen[normalized] = row.id
            }
        }
        if (!untouched && row.id !in errors) {
            CustomTagRules.valueError(row.value)?.let { errors[row.id] = it }
        }
    }
    return errors
}

fun singleCustomTagOperations(rows: List<SingleCustomTagRow>): Map<String, CustomTagOperation> {
    val operations = LinkedHashMap<String, CustomTagOperation>()
    for (row in rows) {
        val originalName = row.originalName?.let(CustomTagRules::normalizeName)
        if (row.removed) {
            if (originalName != null) operations[originalName] = CustomTagOperation.Clear
            continue
        }
        val name = CustomTagRules.normalizeName(row.name)
        if (name.isEmpty()) continue
        if (originalName == null) {
            val value = row.value.trim()
            if (value.isNotEmpty()) operations[name] = CustomTagOperation.Set(value)
        } else if (name == originalName) {
            if (row.value == row.originalDisplay()) continue
            val value = row.value.trim()
            if (value.isNotEmpty()) operations[name] = CustomTagOperation.Set(value)
        } else {
            operations[originalName] = CustomTagOperation.Clear
            val value = row.value.trim()
            if (value.isNotEmpty()) operations[name] = CustomTagOperation.Set(value)
        }
    }
    return operations
}

@Composable
fun CustomTagsHeader(
    emptyText: String?,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.custom_tags_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = onAdd) {
                Icon(
                    painter = painterResource(R.drawable.ic_add_24dp),
                    contentDescription = null,
                )
                Text(stringResource(R.string.custom_tags_add))
            }
        }
        if (emptyText != null) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CustomTagEditorCard(
    name: String,
    value: String,
    onNameChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    nameError: String?,
    valueError: String?,
    supportingValueText: String? = null,
    removed: Boolean = false,
    onRemove: () -> Unit,
    onRestore: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.weight(1f),
                    enabled = !removed,
                    label = { Text(stringResource(R.string.custom_tags_name_hint)) },
                    isError = nameError != null,
                    supportingText =
                        if (nameError != null) {
                            { Text(nameError) }
                        } else {
                            null
                        },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
                if (removed && onRestore != null) {
                    val restoreDescription =
                        if (name.isBlank()) {
                            stringResource(R.string.custom_tags_restore)
                        } else {
                            stringResource(R.string.custom_tags_restore_named, name)
                        }
                    IconButton(onClick = onRestore) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add_24dp),
                            contentDescription = restoreDescription,
                        )
                    }
                } else {
                    val removeDescription =
                        if (name.isBlank()) {
                            stringResource(R.string.custom_tags_remove)
                        } else {
                            stringResource(R.string.custom_tags_remove_named, name)
                        }
                    IconButton(onClick = onRemove) {
                        Icon(
                            painter = painterResource(R.drawable.ic_remove_24dp),
                            contentDescription = removeDescription,
                        )
                    }
                }
            }
            if (removed) {
                Text(
                    text = stringResource(R.string.custom_tags_removed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.custom_tags_value_hint)) },
                    isError = valueError != null,
                    supportingText =
                        if (valueError != null) {
                            { Text(valueError) }
                        } else {
                            null
                        },
                    singleLine = true,
                )
                if (supportingValueText != null) {
                    Text(
                        text = supportingValueText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val trimmedName = name.trim()
                if (trimmedName.isNotEmpty() && !CustomTagRules.isUppercase(trimmedName)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.custom_tags_uppercase_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onNameChange(CustomTagRules.normalizeName(trimmedName)) }) {
                            Text(stringResource(R.string.custom_tags_uppercase_action))
                        }
                    }
                }
            }
        }
    }
}
