package com.cobalto.features.db.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.cobalto.core.database.db_item_resource.DbItemResourceCounts
import com.cobalto.core.presentation.components.CalculationSettingsMenuButton
import com.cobalto.core.presentation.components.ExpandableTopAppBarSearch
import com.cobalto.core.presentation.components.LazyColumnFastScroller
import com.cobalto.core.presentation.theme.*
import com.cobalto.features.db.domain.model.DbItem
import com.cobalto.features.db.domain.model.DbSubItem
import kotlinx.coroutines.flow.collectLatest

@Composable
fun DbItemsScreen(
    db: DbItem,
    viewModel: DbViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var itemsList by remember { mutableStateOf<List<DbSubItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedItem by remember { mutableStateOf<DbSubItem?>(null) }
    var showCreateItemDialog by remember { mutableStateOf(false) }

    val resourceCountsMap by viewModel.resourceCountsMap.collectAsState()
    val decimalFormats by viewModel.decimalFormats.collectAsState()
    val incidenceFormats by viewModel.incidenceFormats.collectAsState()

    LaunchedEffect(db.dbId) {
        viewModel.syncItemsForDb(db.dbId)
        viewModel.getDbItems(db.dbId).collectLatest { items ->
            itemsList = items
            isLoading = false
        }
    }

    if (selectedItem != null) {
        DbItemDetailScreen(
            item = selectedItem!!,
            viewModel = viewModel,
            onBackClick = { selectedItem = null },
            modifier = modifier
        )
    } else {
        val filteredItems = remember(itemsList, searchQuery) {
            if (searchQuery.isBlank()) {
                itemsList
            } else {
                itemsList.filter {
                    it.name.contains(searchQuery, ignoreCase = true) ||
                            (it.code?.contains(searchQuery, ignoreCase = true) == true) ||
                            it.unit.contains(searchQuery, ignoreCase = true)
                }
            }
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        ) {
                            Text(
                                text = db.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${filteredItems.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        ExpandableTopAppBarSearch(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Buscar ítem...",
                            contentDescription = "Buscar ítem",
                            iconButtonSize = 36.dp,
                            iconSize = 20.dp,
                            minExpandedWidth = 150.dp,
                            maxExpandedWidth = 210.dp
                        )

                        CalculationSettingsMenuButton(
                            incidenceFormats = incidenceFormats,
                            onSaveIncidenceFormats = { updatedList ->
                                viewModel.saveIncidenceFormatsLocally(updatedList, db.dbId)
                            },
                            decimalFormats = decimalFormats,
                            onSaveDecimalFormats = { updatedList ->
                                viewModel.saveDecimalFormatsLocally(updatedList)
                            },
                        )
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreateItemDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nuevo ítem"
                    )
                }
            },
            modifier = modifier
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (isLoading && filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No se encontraron elementos",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState()

                    LazyColumnFastScroller(
                        listState = listState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(filteredItems, key = { _, item -> item.itemId }) { index, item ->
                                WhatsAppDbItemRow(
                                    item = item,
                                    counts = resourceCountsMap[item.itemId],
                                    onClick = { selectedItem = item }
                                )
                                if (index < filteredItems.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showCreateItemDialog) {
                CreateDbItemDialog(
                    onDismiss = { showCreateItemDialog = false },
                    onConfirm = { name, code, unit ->
                        viewModel.addDbItem(
                            dbId = db.dbId,
                            name = name,
                            code = code,
                            unit = unit
                        )
                        showCreateItemDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun CreateDbItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, code: String?, unit: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("unid") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Crear Nuevo Ítem",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del Ítem *") },
                    placeholder = { Text("Ej: Excavación manual en terreno semiduro") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = IndustrialShapes.small
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código (Opcional)") },
                    placeholder = { Text("Ej: EXT-001") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = IndustrialShapes.small
                )

                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unidad de Medida *") },
                    placeholder = { Text("Ej: m3, m2, unid") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = IndustrialShapes.small
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), code.trim().ifBlank { null }, unit.trim())
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun WhatsAppDbItemRow(
    item: DbSubItem,
    counts: DbItemResourceCounts?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // WhatsApp Circular Avatar
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (!item.imagePath.isNull_orEmpty()) {
                SubcomposeAsyncImage(
                    model = item.imagePath,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Text(
                            text = item.name.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                )
            } else {
                Text(
                    text = item.name.take(1).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // WhatsApp Style Content
        Column(
            modifier = Modifier.weight(1f)
        ) {
            // Fila 1: Nombre del Ítem solo de extremo a extremo
            Text(
                text = item.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Fila 2: Izquierda = Código + Unidad + Iconos y Cantidades | Derecha = Costo Total en Bs.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lado Izquierdo: Código Chip + Unidad + Iconos de Recursos y Cantidades
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (!item.code.isNull_orEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = item.code ?: "",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = "Unid: ${item.unit}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Iconos y cantidades de recursos seguidos directamente de la unidad
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Materiales (Regla)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = "Materiales",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${counts?.materialsCount ?: 0}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 2. Mano de Obra (Persona)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Mano de Obra",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${counts?.laborCount ?: 0}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 3. Maquinaria / Equipo (Maquinaria)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PrecisionManufacturing,
                                contentDescription = "Maquinaria",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${counts?.equipmentCount ?: 0}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Lado Derecho de la Fila 2: Costo Total en Bs.
                Text(
                    text = "${formatNumber(item.total ?: 0.0)} Bs.",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatNumber(value: Double, decimals: Int = 2): String {
    val factor = when (decimals) {
        3 -> 1000.0
        else -> 100.0
    }
    val rounded = (value * factor).toInt() / factor
    return rounded.toString()
}

private fun String?.isNull_orEmpty(): Boolean = this == null || this.trim().isEmpty()
