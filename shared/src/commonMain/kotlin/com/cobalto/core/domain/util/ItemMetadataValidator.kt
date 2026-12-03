package com.cobalto.core.domain.util

/**
 * Metadatos básicos validados y normalizados (con trim) de un ítem.
 */
data class ValidatedItemMetadata(
    val name: String,
    val code: String?,
    val unit: String,
)

data class ItemMetadataValidationResult(
    val data: ValidatedItemMetadata?,
    val nameError: String? = null,
    val unitError: String? = null,
)

/**
 * Fuente única de validación y normalización (trim) de nombre, código y unidad de un ítem,
 * reutilizada por el diálogo de metadatos y los ViewModels de Base de datos y Presupuesto.
 */
object ItemMetadataValidator {
    const val BLANK_NAME_ERROR = "El nombre del ítem no puede estar en blanco"
    const val BLANK_UNIT_ERROR = "La unidad de medida no puede estar en blanco"

    fun validateName(name: String): String? =
        if (name.isBlank()) BLANK_NAME_ERROR else null

    fun validateUnit(unit: String): String? =
        if (unit.isBlank()) BLANK_UNIT_ERROR else null

    fun validateAndTrim(
        name: String,
        code: String?,
        unit: String,
    ): ItemMetadataValidationResult {
        val trimmedName = name.trim()
        val trimmedCode = code?.trim()?.ifEmpty { null }
        val trimmedUnit = unit.trim()

        val nameError = if (trimmedName.isEmpty()) BLANK_NAME_ERROR else null
        val unitError = if (trimmedUnit.isEmpty()) BLANK_UNIT_ERROR else null

        val data = if (nameError == null && unitError == null) {
            ValidatedItemMetadata(
                name = trimmedName,
                code = trimmedCode,
                unit = trimmedUnit,
            )
        } else {
            null
        }

        return ItemMetadataValidationResult(
            data = data,
            nameError = nameError,
            unitError = unitError,
        )
    }
}
