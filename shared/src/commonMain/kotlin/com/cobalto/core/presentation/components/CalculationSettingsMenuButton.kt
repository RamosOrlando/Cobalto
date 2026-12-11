package com.cobalto.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.apu.domain.model.ResourceSummaryItem
import com.cobalto.features.decimal_format.domain.model.DecimalFormat
import com.cobalto.features.decimal_format.presentation.DecimalFormatDialog
import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.incidence_format.presentation.IncidenceFormatDialog

/**
 * Botón reutilizable de configuración (ícono de engranaje) con menú desplegable para:
 * - Parámetros de cálculo ([IncidenceFormatDialog])
 * - Número de decimales ([DecimalFormatDialog])
 * - Resumen de Materiales, Mano de Obra y Equipo ([ResourceSummaryDialog])
 *
 * Cada pantalla inyecta su propia fuente de datos y callback de guardado
 * (p. ej. tabla global `IncidenceFormat` en Base de datos vs tabla `ProjectIncidenceFormat` en Presupuesto).
 */
@Composable
fun CalculationSettingsMenuButton(
    incidenceFormats: List<IncidenceFormat>,
    onSaveIncidenceFormats: (List<IncidenceFormat>) -> Unit,
    decimalFormats: List<DecimalFormat>,
    onSaveDecimalFormats: (List<DecimalFormat>) -> Unit,
    modifier: Modifier = Modifier,
    resourcesSummary: List<ResourceSummaryItem> = emptyList(),
    showQuantityAndSubtotal: Boolean = false,
    onResourceUnitPriceChange: ((ResourceSummaryItem, Double) -> Unit)? = null,
    onExportToExcel: (() -> Unit)? = null,
    buttonSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    contentDescription: String = "Configuraciones",
) {
    var showSettingsMenu by remember { mutableStateOf(value = false) }
    var showIncidenceFormatDialog by remember { mutableStateOf(value = false) }
    var showDecimalFormatDialog by remember { mutableStateOf(value = false) }
    var selectedResourceCategory by remember { mutableStateOf<ResourceFilterType?>(null) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { showSettingsMenu = true },
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(iconSize),
            )
        }

        DropdownMenu(
            expanded = showSettingsMenu,
            onDismissRequest = { showSettingsMenu = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Parámetros de cálculo",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = {
                    showSettingsMenu = false
                    showIncidenceFormatDialog = true
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = "Número de decimales",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = {
                    showSettingsMenu = false
                    showDecimalFormatDialog = true
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            ResourceFilterType.entries.forEach { category ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = category.displayTitle(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = category.categoryIcon(),
                            contentDescription = null,
                            tint = category.categoryTint(),
                        )
                    },
                    onClick = {
                        showSettingsMenu = false
                        selectedResourceCategory = category
                    },
                )
            }

            if (onExportToExcel != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Exportar a Excel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = Color(0xFF1D6F42),
                        )
                    },
                    onClick = {
                        showSettingsMenu = false
                        onExportToExcel()
                    },
                )
            }
        }
    }

    if (showIncidenceFormatDialog) {
        IncidenceFormatDialog(
            initialFormats = incidenceFormats,
            onDismiss = { showIncidenceFormatDialog = false },
            onSave = onSaveIncidenceFormats,
        )
    }

    if (showDecimalFormatDialog) {
        DecimalFormatDialog(
            initialFormats = decimalFormats,
            onDismiss = { showDecimalFormatDialog = false },
            onSave = onSaveDecimalFormats,
        )
    }

    selectedResourceCategory?.let { category ->
        val filteredResources = remember(resourcesSummary, category) {
            resourcesSummary.filter { it.type == category }
        }
        ResourceSummaryDialog(
            category = category,
            resources = filteredResources,
            showQuantityAndSubtotal = showQuantityAndSubtotal,
            onDismiss = { selectedResourceCategory = null },
            onUnitPriceChange = onResourceUnitPriceChange,
        )
    }
}
