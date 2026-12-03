package com.cobalto.core.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobalto.core.domain.util.ItemMetadataValidator
import com.cobalto.core.presentation.theme.IndustrialShapes

/**
 * Diálogo reutilizable para crear o editar los datos básicos de un ítem
 * (nombre, código opcional y unidad de medida).
 */
@Composable
fun ItemMetadataDialog(
    dialogTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, code: String?, unit: String) -> Unit,
    initialName: String = "",
    initialCode: String? = null,
    initialUnit: String = "unid",
    confirmButtonText: String = "Guardar",
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var code by remember(initialCode) { mutableStateOf(initialCode.orEmpty()) }
    var unit by remember(initialUnit) { mutableStateOf(initialUnit) }
    var nameError by remember(initialName) { mutableStateOf<String?>(null) }
    var unitError by remember(initialUnit) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = dialogTitle,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = ItemMetadataValidator.validateName(it)
                    },
                    label = { Text("Nombre del Ítem *") },
                    placeholder = { Text("Ej: Excavación manual en terreno semiduro") },
                    isError = nameError != null,
                    supportingText = nameError?.let { errorMsg ->
                        { Text(text = errorMsg, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = IndustrialShapes.small,
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código (Opcional)") },
                    placeholder = { Text("Ej: EXT-001") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = IndustrialShapes.small,
                )

                OutlinedTextField(
                    value = unit,
                    onValueChange = {
                        unit = it
                        unitError = ItemMetadataValidator.validateUnit(it)
                    },
                    label = { Text("Unidad de Medida *") },
                    placeholder = { Text("Ej: m3, m2, unid") },
                    isError = unitError != null,
                    supportingText = unitError?.let { errorMsg ->
                        { Text(text = errorMsg, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = IndustrialShapes.small,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validation = ItemMetadataValidator.validateAndTrim(
                        name = name,
                        code = code,
                        unit = unit,
                    )
                    nameError = validation.nameError
                    unitError = validation.unitError

                    validation.data?.let { valid ->
                        onConfirm(valid.name, valid.code, valid.unit)
                    }
                },
                shape = IndustrialShapes.small,
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        shape = IndustrialShapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
    )
}
