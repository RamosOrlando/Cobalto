package com.cobalto.features.apu.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.common.domain.model.Resource
import com.cobalto.core.presentation.components.AdaptiveMultiAddPickerLayout
import com.cobalto.core.presentation.components.ItemMetadataDialog
import com.cobalto.core.presentation.components.rememberMultiAddPickerState
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.apu.domain.model.ApuCategorySection
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.apu.presentation.components.AddResourcePanelContent
import com.cobalto.features.apu.presentation.components.ApuGrandTotalRow
import com.cobalto.features.apu.presentation.components.ApuIncidenciasBlock
import com.cobalto.features.apu.presentation.components.ApuSectionBlock
import com.cobalto.features.apu.presentation.components.ApuTableHeaderRow
import com.cobalto.features.apu.presentation.components.panelTitle
import com.cobalto.features.incidence_format.domain.util.EvaluatedIncidence

@Composable
fun ApuDetailContent(
    title: String,
    code: String?,
    unit: String,
    apuSections: List<ApuCategorySection>,
    evaluatedIncidences: List<EvaluatedIncidence>,
    grandTotal: Double,
    onBackClick: () -> Unit,
    onQuantityChange: (ApuResourceItem, Double) -> Unit,
    onDeleteResource: (ApuResourceItem) -> Unit,
    onAddResourceSelected: (Resource) -> Unit,
    modifier: Modifier = Modifier,
    onReorderResources: ((List<ApuResourceItem>) -> Unit)? = null,
    onEditItemMetadata: ((name: String, code: String?, unit: String) -> Unit)? = null,
) {
    val resourcePickerState = rememberMultiAddPickerState<ResourceFilterType>()
    var showEditMetadataDialog by remember { mutableStateOf(value = false) }
    val existingResourceIds = remember(apuSections) {
        apuSections.asSequence().flatMap { it.items }.mapNotNull { it.code }.toSet()
    }

    if (showEditMetadataDialog && (onEditItemMetadata != null)) {
        ItemMetadataDialog(
            dialogTitle = "Editar Ítem",
            initialName = title,
            initialCode = code,
            initialUnit = unit,
            onDismiss = { showEditMetadataDialog = false },
            onConfirm = { newName, newCode, newUnit ->
                onEditItemMetadata(newName, newCode, newUnit)
                showEditMetadataDialog = false
            },
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val isMetadataEditable = onEditItemMetadata != null
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(IndustrialShapes.small)
                            .then(
                                if (isMetadataEditable) {
                                    Modifier.clickable { showEditMetadataDialog = true }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (!code.isNullOrBlank()) "Código: $code | Unidad: $unit" else "Unidad: $unit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isMetadataEditable) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar datos del ítem",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        AdaptiveMultiAddPickerLayout(
            state = resourcePickerState,
            pickerTitle = { filterType -> filterType.panelTitle() },
            pickerSubtitle = { "Selecciona los recursos que deseas agregar." },
            finishButtonText = "Listo",
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            pickerContent = { filterType ->
                AddResourcePanelContent(
                    filterType = filterType,
                    existingResourceIds = existingResourceIds,
                    onResourceSelected = { resource ->
                        resourcePickerState.recordAddition()
                        onAddResourceSelected(resource)
                    }
                )
            },
            mainContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = IndustrialShapes.small,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = IndustrialShapes.small
                            )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ApuTableHeaderRow()

                            HorizontalDivider(thickness = 2.dp, color = Color.Black)

                            apuSections.forEach { section ->
                                ApuSectionBlock(
                                    section = section,
                                    onAddClick = { resourcePickerState.open(section.type) },
                                    onQuantityChange = onQuantityChange,
                                    onDeleteResource = onDeleteResource,
                                    onReorderResources = onReorderResources
                                )
                                HorizontalDivider(thickness = 1.5.dp, color = Color.Black)
                            }

                            if (evaluatedIncidences.any { it.incidence.isVisible && it.incidence.formula.trim() != "1" }) {
                                ApuIncidenciasBlock(evaluatedIncidences = evaluatedIncidences)
                                HorizontalDivider(thickness = 2.dp, color = Color.Black)
                            }

                            ApuGrandTotalRow(grandTotal = grandTotal)
                        }
                    }
                }
            }
        )
    }
}
