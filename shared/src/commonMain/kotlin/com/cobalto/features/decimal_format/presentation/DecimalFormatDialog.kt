package com.cobalto.features.decimal_format.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.decimal_format.domain.model.DecimalFormat

@Composable
fun DecimalFormatDialog(
    initialFormats: List<DecimalFormat>,
    onDismiss: () -> Unit,
    onSave: (List<DecimalFormat>) -> Unit,
) {
    val baseFormats = remember(initialFormats) {
        initialFormats.ifEmpty {
            listOf(
                DecimalFormat(decimalId = "df_1", codigo = "PU_PRICE", name = "Precio Unitario Insumo", number = 2),
                DecimalFormat(decimalId = "df_2", codigo = "PU_QTY", name = "Cantidad Insumo", number = 2),
                DecimalFormat(decimalId = "df_3", codigo = "PU_TOTAL", name = "Costo Parcial APU", number = 2),
                DecimalFormat(decimalId = "df_4", codigo = "PRES_PRICE", name = "Precio Unitario Rubro", number = 2),
                DecimalFormat(decimalId = "df_5", codigo = "PRES_QTY", name = "Cantidad Rubro", number = 2),
                DecimalFormat(decimalId = "df_6", codigo = "PRES_TOTAL", name = "Monto Total Presupuesto", number = 2),
            )
        }
    }

    val editedNumbers = remember(baseFormats) {
        mutableStateMapOf<String, String>().apply {
            baseFormats.forEach { format ->
                val num = if (format.number in 1..5) format.number else 2
                put(format.decimalId, num.toString())
            }
        }
    }

    val puFormats = remember(baseFormats) {
        baseFormats.filter { it.codigo.uppercase().startsWith("PU") }
    }
    val budgetFormats = remember(baseFormats) {
        baseFormats.filter { !it.codigo.uppercase().startsWith("PU") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Número de decimales",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (puFormats.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Precios Unitarios",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))

                        puFormats.forEach { format ->
                            DecimalFormatRow(
                                format = format,
                                textValue = editedNumbers[format.decimalId] ?: "2",
                                onValueChange = { newText ->
                                    editedNumbers[format.decimalId] = newText
                                },
                            )
                        }
                    }
                }

                if (budgetFormats.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Presupuesto",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))

                        budgetFormats.forEach { format ->
                            DecimalFormatRow(
                                format = format,
                                textValue = editedNumbers[format.decimalId] ?: "2",
                                onValueChange = { newText ->
                                    editedNumbers[format.decimalId] = newText
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedList = baseFormats.map { format ->
                        val text = editedNumbers[format.decimalId]
                        val parsed = text?.toIntOrNull()
                        val validNum = if ((parsed != null) && (parsed in 1..5)) parsed else 2
                        format.copy(number = validNum)
                    }
                    onSave(updatedList)
                    onDismiss()
                },
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun DecimalFormatRow(
    format: DecimalFormat,
    textValue: String,
    onValueChange: (String) -> Unit,
) {
    val currentNum = textValue.toIntOrNull() ?: 2

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = format.name,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Código: ${format.codigo}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DecimalStepperField(
            value = textValue,
            onValueChange = onValueChange,
            onIncrement = {
                val next = (currentNum + 1).coerceAtMost(5)
                onValueChange(next.toString())
            },
            onDecrement = {
                val prev = (currentNum - 1).coerceAtLeast(1)
                onValueChange(prev.toString())
            },
            enabledUp = currentNum < 5,
            enabledDown = currentNum > 1,
        )
    }
}

@Composable
private fun DecimalStepperField(
    value: String,
    onValueChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    enabledUp: Boolean,
    enabledDown: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = IndustrialShapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                shape = IndustrialShapes.small,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(44.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = { input ->
                    val digit = input.filter { it.isDigit() }
                    if (digit.isEmpty()) {
                        onValueChange("")
                    } else {
                        val num = digit.takeLast(1).toIntOrNull() ?: 2
                        val clamped = num.coerceIn(1, 5)
                        onValueChange(clamped.toString())
                    }
                },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier
                    .width(40.dp)
                    .padding(horizontal = 2.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            )

            Column(
                modifier = Modifier
                    .width(30.dp)
                    .fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            if (enabledUp) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                        )
                        .clickable(enabled = enabledUp, onClick = onIncrement),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Incrementar",
                        tint = if (enabledUp) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            if (enabledDown) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                        )
                        .clickable(enabled = enabledDown, onClick = onDecrement),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Decrementar",
                        tint = if (enabledDown) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
