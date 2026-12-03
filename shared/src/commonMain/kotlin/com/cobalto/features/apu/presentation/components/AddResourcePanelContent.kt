package com.cobalto.features.apu.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.common.domain.model.Resource
import com.cobalto.core.common.util.parseDateSortKey
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.apu.presentation.ApuResourcePickerViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun ResourceFilterType.panelTitle(): String = when (this) {
    ResourceFilterType.MATERIALS -> "Agregar Material"
    ResourceFilterType.LABOR -> "Agregar Mano de Obra"
    ResourceFilterType.EQUIPMENT -> "Agregar Equipo / Maquinaria"
}

@Composable
internal fun AddResourcePanelContent(
    filterType: ResourceFilterType,
    onResourceSelected: (Resource) -> Unit,
    modifier: Modifier = Modifier,
    existingResourceIds: Set<String> = emptySet(),
    viewModel: ApuResourcePickerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(filterType) {
        viewModel.refreshCatalog()
    }

    val filteredResources = remember(uiState.resources, uiState.makersMap, filterType, searchQuery) {
        val byType = uiState.resources.filter {
            ResourceFilterType.fromSectionId(it.resource.sectionId) == filterType
        }
        if (searchQuery.isBlank()) {
            byType
        } else {
            byType.filter { item ->
                val makerName = uiState.makersMap[item.resource.makerId] ?: item.maker.name
                item.resource.name.contains(searchQuery, ignoreCase = true) ||
                    item.resource.unit.contains(searchQuery, ignoreCase = true) ||
                    makerName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar recurso, unidad o fabricante...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                    }
                }
            },
            singleLine = true,
            shape = IndustrialShapes.small
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.isLoading && filteredResources.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (filteredResources.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay recursos disponibles",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
            ) {
                items(filteredResources, key = { it.resource.resourceId }) { item ->
                    val displayPrice = item.resource.price
                        ?: item.prices.maxByOrNull { parseDateSortKey(it.priceHistory.quoteDate) }?.priceHistory?.price
                        ?: 0.0
                    val isAlreadyAdded = item.resource.resourceId in existingResourceIds

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAlreadyAdded) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(enabled = !isAlreadyAdded) {
                                val selectedResource = item.resource.copy(price = displayPrice)
                                onResourceSelected(selectedResource)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = item.resource.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Unidad: ${item.resource.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isAlreadyAdded) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Agregado",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${formatApuNumber(displayPrice)} Bs.",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
