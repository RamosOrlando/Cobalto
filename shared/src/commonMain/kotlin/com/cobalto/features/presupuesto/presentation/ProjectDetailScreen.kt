package com.cobalto.features.presupuesto.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem
import com.cobalto.features.presupuesto.domain.model.ProjectModule
import com.cobalto.features.presupuesto.presentation.components.AddItemDialog
import com.cobalto.features.presupuesto.presentation.components.AddModuleDialog
import com.cobalto.features.presupuesto.presentation.components.DbItemPickerDialog
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun ProjectDetailScreen(
    project: Project,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectViewModel = koinViewModel()
) {
    var selectedProjectItem by remember { mutableStateOf<ProjectItem?>(null) }

    if (selectedProjectItem != null) {
        ProjectItemDetailScreen(
            project = project,
            item = selectedProjectItem!!,
            viewModel = viewModel,
            onBackClick = { selectedProjectItem = null },
            modifier = modifier
        )
        return
    }

    var showAddModuleDialog by remember { mutableStateOf(false) }
    var selectedModuleForAddItem by remember { mutableStateOf<ProjectModule?>(null) }

    val modules by viewModel.getModulesForProject(project.projectId).collectAsState(initial = emptyList())
    val projectTotal by viewModel.getProjectTotalAmount(project.projectId).collectAsState(initial = 0.0)

    if (showAddModuleDialog) {
        AddModuleDialog(
            onDismiss = { showAddModuleDialog = false },
            onAddModule = { code, title ->
                viewModel.addModule(project.projectId, code, title)
                showAddModuleDialog = false
            }
        )
    }

    selectedModuleForAddItem?.let { mod ->
        AddItemDialog(
            moduleTitle = "${mod.code} ${mod.title}",
            onDismiss = { selectedModuleForAddItem = null },
            onAddItem = { code, name, unit, quantity, unitPrice ->
                viewModel.addItem(
                    projectId = project.projectId,
                    moduleId = mod.moduleId,
                    code = code,
                    name = name,
                    unit = unit,
                    quantity = quantity,
                    unitPrice = unitPrice
                )
                selectedModuleForAddItem = null
            }
        )
    }

    var targetModuleForAddItem by remember { mutableStateOf<ProjectModule?>(null) }
    var showDbItemPicker by remember { mutableStateOf(false) }
    val availableDbs by viewModel.availableDbs.collectAsState()

    if (showDbItemPicker) {
        DbItemPickerDialog(
            availableDbs = availableDbs,
            viewModel = viewModel,
            onDismiss = { showDbItemPicker = false },
            onSelectDbItem = { dbSubItem ->
                val targetModule = targetModuleForAddItem ?: modules.firstOrNull()
                val targetModuleId = targetModule?.moduleId ?: ""
                viewModel.importDbItemToModule(
                    projectId = project.projectId,
                    moduleId = targetModuleId,
                    dbSubItem = dbSubItem
                )
                showDbItemPicker = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Bar (Barra 1 - Encabezado del Proyecto)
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
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Flecha de volver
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

                // Icono "+" a la derecha de la flecha de volver para crear un nuevo módulo
                IconButton(
                    onClick = { showAddModuleDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Crear Módulo Nuevo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Archivo: ${project.filePath}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = IndustrialShapes.small
                ) {
                    Text(
                        text = "Total: S/ ${formatDouble(projectTotal)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = { viewModel.onShowIncidenceDialog() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opciones del Proyecto",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // List of Modules
        val displayModules = if (modules.isEmpty()) {
            listOf(
                ProjectModule(
                    moduleId = "default_m01",
                    code = "M01",
                    title = "PRESUPUESTO",
                    orderIndex = 0,
                    items = emptyList()
                )
            )
        } else {
            modules
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(displayModules, key = { it.moduleId }) { module ->
                ModuleCardBlock(
                    module = module,
                    onAddItemClick = {
                        targetModuleForAddItem = module
                        showDbItemPicker = true
                    },
                    onItemClick = { item -> selectedProjectItem = item },
                    onReorderItems = { moduleId, reorderedIds ->
                        viewModel.reorderProjectItems(project.projectId, moduleId, reorderedIds)
                    },
                    onDeleteItem = { itemId -> viewModel.deleteItem(project.projectId, itemId) }
                )
            }
        }
    }
}

@Composable
fun ModuleCardBlock(
    module: ProjectModule,
    onAddItemClick: () -> Unit,
    onItemClick: (ProjectItem) -> Unit,
    onReorderItems: (moduleId: String, reorderedItemIds: List<String>) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var localItems by remember(module.items) { mutableStateOf(module.items) }
    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(module.items) {
        if (draggingItemId == null) {
            localItems = module.items
        }
    }

    val isModuleActiveForDrag = draggingItemId != null
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 44.dp.toPx() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isModuleActiveForDrag) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = IndustrialShapes.medium,
        border = if (isModuleActiveForDrag) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isModuleActiveForDrag) 6.dp else 2.dp
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Module Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isModuleActiveForDrag) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${module.code} ${module.title}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "(S/ ${formatDouble(module.totalAmount)})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddItemClick, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Agregar Ítem",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Items Table
            if (localItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin ítems en este módulo. Presiona '+' para agregar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Table Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Código", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f))
                        Text("Descripción", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(2.2f))
                        Text("Und", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                        Text("Metrado", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f))
                        Text("P.Unit", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f))
                        Text("Parcial", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.0f))
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    localItems.forEachIndexed { index, item ->
                        key(item.itemId) {
                            val isDraggingThisItem = item.itemId == draggingItemId

                            ItemTableRow(
                                item = item,
                                displayIndex = index + 1,
                                isDragging = isDraggingThisItem,
                                dragOffsetY = if (isDraggingThisItem) draggingOffsetY else 0f,
                                onClick = { onItemClick(item) },
                                onDragStart = {
                                    draggingItemId = item.itemId
                                    draggingOffsetY = 0f
                                },
                                onDrag = { dragAmountY ->
                                    draggingOffsetY += dragAmountY
                                    val currentIndex = localItems.indexOfFirst { it.itemId == item.itemId }
                                    if (currentIndex != -1) {
                                        val steps = (draggingOffsetY / rowHeightPx).toInt()
                                        if (steps != 0) {
                                            val targetIndex = (currentIndex + steps).coerceIn(0, localItems.lastIndex)
                                            if (targetIndex != currentIndex) {
                                                val stepsMoved = targetIndex - currentIndex
                                                localItems = localItems.toMutableList().apply {
                                                    val moved = removeAt(currentIndex)
                                                    add(targetIndex, moved)
                                                }
                                                draggingOffsetY -= stepsMoved * rowHeightPx
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingItemId = null
                                    draggingOffsetY = 0f
                                    onReorderItems(module.moduleId, localItems.map { it.itemId })
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ItemTableRow(
    item: ProjectItem,
    displayIndex: Int,
    isDragging: Boolean,
    dragOffsetY: Float,
    onClick: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                shadowElevation = if (isDragging) 12f else 0f
            }
            .background(
                if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.code.takeIf { !it.isNullOrBlank() } ?: "$displayIndex",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = item.name,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(2.2f)
                .pointerInput(item.itemId) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.y)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                }
        )
        Text(text = item.unit, fontSize = 12.sp, modifier = Modifier.weight(0.6f))
        Text(text = formatDouble(item.quantity), fontSize = 12.sp, modifier = Modifier.weight(0.9f))
        Text(text = formatDouble(item.unitPrice), fontSize = 12.sp, modifier = Modifier.weight(0.9f))
        Text(text = formatDouble(item.totalAmount), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.0f))
    }
}

private fun formatDouble(value: Double): String {
    val rounded = (value * 100).toLong() / 100.0
    return rounded.toString()
}
