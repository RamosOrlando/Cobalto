package com.cobalto.features.presupuesto.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.presentation.components.ExpandableTopAppBarSearch
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.db.domain.model.DbItem
import com.cobalto.features.db.domain.model.DbSubItem
import com.cobalto.features.presupuesto.presentation.ProjectViewModel
import kotlin.math.roundToInt

fun resolveDefaultPickerDb(availableDbs: List<DbItem>): DbItem? {
    return availableDbs.find { it.name.contains("Edificaci", ignoreCase = true) }
        ?: availableDbs.firstOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.DbItemPickerContent(
    availableDbs: List<DbItem>,
    viewModel: ProjectViewModel,
    onSelectDbItem: (DbSubItem) -> Unit,
) {
    var selectedDbId by remember { mutableStateOf<String?>(null) }
    val selectedDb = remember(availableDbs, selectedDbId) {
        availableDbs.find { it.dbId == selectedDbId } ?: resolveDefaultPickerDb(availableDbs)
    }

    var dbDropdownExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var dbItems by remember { mutableStateOf<List<DbSubItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val addedCountByItemId = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(availableDbs.isEmpty()) {
        if (availableDbs.isEmpty()) {
            viewModel.refreshDbData()
        }
    }

    LaunchedEffect(selectedDb?.dbId) {
        if (selectedDb != null) {
            isLoading = true
            dbItems = emptyList()
            viewModel.syncDbItemsForDb(selectedDb.dbId)
            viewModel.getDbItems(selectedDb.dbId).collect { items ->
                dbItems = items
                isLoading = false
            }
        } else {
            dbItems = emptyList()
            isLoading = availableDbs.isEmpty()
        }
    }

    val filteredItems = remember(dbItems, searchQuery) {
        if (searchQuery.isBlank()) {
            dbItems
        } else {
            dbItems.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                        (it.code?.contains(searchQuery, ignoreCase = true) == true)
            }
        }
    }

    // Fila superior: Selector de Base de Datos + Buscador expandible
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val showDropdownWhileSearching = maxWidth >= 320.dp
        val isDropdownVisible = !isSearchExpanded || showDropdownWhileSearching

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isDropdownVisible) {
                ExposedDropdownMenuBox(
                    expanded = dbDropdownExpanded,
                    onExpandedChange = {
                        if (availableDbs.isNotEmpty()) {
                            dbDropdownExpanded = !dbDropdownExpanded
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    OutlinedTextField(
                        value = selectedDb?.name ?: "Cargando...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Base de datos") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dbDropdownExpanded)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = IndustrialShapes.small,
                    )

                    ExposedDropdownMenu(
                        expanded = dbDropdownExpanded,
                        onDismissRequest = { dbDropdownExpanded = false },
                    ) {
                        availableDbs.forEach { db ->
                            val isSelected = db.dbId == selectedDb?.dbId
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = db.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Seleccionada",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    selectedDbId = db.dbId
                                    dbDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            ExpandableTopAppBarSearch(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar ítem...",
                contentDescription = "Buscar ítem",
                iconButtonSize = 40.dp,
                iconSize = 22.dp,
                expandedHeight = 44.dp,
                minExpandedWidth = 140.dp,
                maxExpandedWidth = 175.dp,
                fillMaxWidthWhenExpanded = !showDropdownWhileSearching,
                onExpandedChange = { expanded ->
                    isSearchExpanded = expanded
                    if (expanded) {
                        dbDropdownExpanded = false
                    }
                },
                modifier = if (isSearchExpanded && !showDropdownWhileSearching) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.padding(top = 6.dp)
                },
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else if (filteredItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No se encontraron ítems en esta base de datos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filteredItems, key = { it.itemId }) { item ->
                val itemAddedCount = addedCountByItemId[item.itemId] ?: 0
                val wasAdded = itemAddedCount > 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            addedCountByItemId[item.itemId] = itemAddedCount + 1
                            onSelectDbItem(item)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (wasAdded) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                    ),
                    shape = IndustrialShapes.small,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Fila 1: Nombre del ítem en una sola línea de extremo a extremo
                        Text(
                            text = item.name,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Fila 2: Unidad a la izquierda y precio a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Unidad: ${item.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (wasAdded) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = "+$itemAddedCount",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "${formatItemAmount(item.total ?: 0.0)} Bs.",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatItemAmount(value: Double): String {
    val rounded = (value * 100.0).roundToInt() / 100.0
    return rounded.toString()
}
