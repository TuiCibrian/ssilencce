package com.ssilencce.data.local

import com.ssilencce.core.model.tag.CustomTagOperation
import com.ssilencce.core.model.tag.CustomTagRules
import com.ssilencce.core.model.tag.CustomTagWriteResult
import com.ssilencce.core.model.tag.FieldOperation
import com.ssilencce.core.model.tag.FieldWriteResult
import com.ssilencce.core.model.tag.FieldWriteStatus
import com.ssilencce.core.model.tag.FileWriteStatus
import com.ssilencce.core.model.tag.TagEditField
import com.ssilencce.core.model.tag.TagEditPlan

/**
 * Compares the requested plan with the property map that TagLib persisted.
 *
 * TagLib's savePropertyMap only returns a boolean and discards its unsupported-property map, so
 * this read-back is the source of truth for per-field success.
 */
object TagWriteVerifier {
    fun verify(
        plan: TagEditPlan,
        before: Map<String, Array<String>>,
        after: Map<String, Array<String>>,
    ): List<FieldWriteResult> =
        TagEditField.entries.map { field ->
            val operation = plan.operationFor(field)
            val beforeValue = normalize(before[field.propertyKey])
            val afterValue = normalize(after[field.propertyKey])
            val status =
                when (operation) {
                    FieldOperation.Keep -> {
                        if (beforeValue == afterValue) {
                            FieldWriteStatus.KEPT
                        } else {
                            FieldWriteStatus.KEPT_CHANGED
                        }
                    }

                    is FieldOperation.Set -> {
                        val expected = operation.value.trim()
                        when {
                            expected.isEmpty() -> FieldWriteStatus.NOT_ATTEMPTED
                            afterValue == null -> FieldWriteStatus.UNSUPPORTED
                            afterValue == expected -> FieldWriteStatus.WRITTEN
                            else -> FieldWriteStatus.MISMATCH
                        }
                    }

                    FieldOperation.Clear -> {
                        if (afterValue == null) {
                            FieldWriteStatus.CLEARED
                        } else {
                            FieldWriteStatus.MISMATCH
                        }
                    }
                }
            FieldWriteResult(field, operation, status)
        }

    fun verifyCustom(
        operations: Map<String, CustomTagOperation>,
        after: Map<String, Array<String>>,
    ): List<CustomTagWriteResult> =
        operations.map { (rawName, operation) ->
            val name = CustomTagRules.normalizeName(rawName)
            val afterEntry = after.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }
            val afterValue = normalize(afterEntry?.value)
            val status =
                when (operation) {
                    is CustomTagOperation.Set -> {
                        val expected = operation.value.trim()
                        when {
                            expected.isEmpty() -> FieldWriteStatus.NOT_ATTEMPTED
                            afterValue == null -> FieldWriteStatus.UNSUPPORTED
                            afterValue == expected -> FieldWriteStatus.WRITTEN
                            else -> FieldWriteStatus.MISMATCH
                        }
                    }

                    CustomTagOperation.Clear -> {
                        if (afterValue == null) {
                            FieldWriteStatus.CLEARED
                        } else {
                            FieldWriteStatus.MISMATCH
                        }
                    }
                }
            CustomTagWriteResult(name, operation, status)
        }

    fun fileStatus(
        results: List<FieldWriteResult>,
        customResults: List<CustomTagWriteResult> = emptyList(),
    ): FileWriteStatus {
        val requested = results.filter { it.operation !is FieldOperation.Keep }
        val successfulStandard =
            requested.count {
                it.status == FieldWriteStatus.WRITTEN || it.status == FieldWriteStatus.CLEARED
            }
        val successfulCustom =
            customResults.count {
                it.status == FieldWriteStatus.WRITTEN || it.status == FieldWriteStatus.CLEARED
            }
        val requestedCount = requested.size + customResults.size
        val successful = successfulStandard + successfulCustom
        val keptChanged = results.any { it.status == FieldWriteStatus.KEPT_CHANGED }
        return when {
            requestedCount == 0 -> FileWriteStatus.UNCHANGED
            successful == 0 -> FileWriteStatus.FAILED
            successful < requestedCount -> FileWriteStatus.PARTIAL
            keptChanged -> FileWriteStatus.PARTIAL
            else -> FileWriteStatus.SUCCEEDED
        }
    }

    fun normalize(values: Array<String>?): String? {
        if (values == null) {
            return null
        }
        val normalized = values.map { it.trim() }.filter { it.isNotEmpty() }
        return normalized.takeIf { it.isNotEmpty() }?.joinToString("; ")
    }
}
