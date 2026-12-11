package com.cobalto.features.presupuesto.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.cobalto.core.presentation.components.AdaptiveMultiAddPickerLayout
import com.cobalto.core.presentation.components.CalculationSettingsMenuButton
import com.cobalto.core.presentation.components.ReorderableColumn
import com.cobalto.core.presentation.components.SwipeToRevealDeleteBox
import com.cobalto.core.presentation.components.rememberMultiAddPickerState
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem
import com.cobalto.features.presupuesto.domain.model.ProjectModule
import com.cobalto.features.presupuesto.presentation.components.AddModuleDialog
import com.cobalto.features.presupuesto.presentation.components.DbItemPickerContent
import org.koin.compose.viewmodel.koinViewModel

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

    val modules by viewModel.getModulesForProject(project.projectId).collectAsState(initial = emptyList())
    val projectTotal by viewModel.getProjectTotalAmount(project.projectId).collectAsState(initial = 0.0)
    val projectIncidences by viewModel.getProjectIncidenceFormats(project.projectId).collectAsState(initial = emptyList())
    val projectResources by remember(project.projectId) {
        viewModel.getProjectResourcesSummary(project.projectId)
    }.collectAsState(initial = emptyList())
    val decimalFormats by viewModel.decimalFormats.collectAsState()
    val exportUiState by viewModel.exportUiState.collectAsState()

    if (showAddModuleDialog) {
        AddModuleDialog(
            onDismiss = { showAddModuleDialog = false },
            onAddModule = { code, title ->
                viewModel.addModule(project.projectId, code, title)
                showAddModuleDialog = false
            }
        )
    }

    when (val state = exportUiState) {
        BudgetExportUiState.Idle -> Unit
        BudgetExportUiState.Exporting -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Exportando a Excel") },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text("Generando archivo del presupuesto...")
                    }
                },
                confirmButton = {},
            )
        }
        is BudgetExportUiState.Success -> {
            AlertDialog(
                onDismissRequest = { viewModel.clearExportState() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF1D6F42),
                    )
                },
                title = { Text("Presupuesto exportado") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("El archivo Excel se guardó correctamente en:")
                        Text(
                            text = state.filePath,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearExportState() }) {
                        Text("Aceptar")
                    }
                },
            )
        }
        is BudgetExportUiState.Error -> {
            AlertDialog(
                onDismissRequest = { viewModel.clearExportState() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = { Text("Error al exportar") },
                text = { Text(state.message) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearExportState() }) {
                        Text("Cerrar")
                    }
                },
            )
        }
    }

    val itemPickerState = rememberMultiAddPickerState<ProjectModule>(
        targetKey = { it.moduleId }
    )
    val availableDbs by viewModel.availableDbs.collectAsState()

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

                Text(
                    text = project.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Total: ${formatDouble(projectTotal)} Bs.",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.width(4.dp))

                CalculationSettingsMenuButton(
                    incidenceFormats = projectIncidences,
                    onSaveIncidenceFormats = { updatedList ->
                        viewModel.saveProjectIncidenceFormats(project.projectId, updatedList)
                    },
                    decimalFormats = decimalFormats,
                    onSaveDecimalFormats = { updatedList ->
                        viewModel.saveDecimalFormatsLocally(updatedList)
                    },
                    resourcesSummary = projectResources,
                    showQuantityAndSubtotal = true,
                    onResourceUnitPriceChange = { resource, newPrice ->
                        viewModel.updateProjectResourceUnitPrice(
                            projectId = project.projectId,
                            resourceId = resource.resourceId,
                            unitPrice = newPrice,
                        )
                    },
                    onExportToExcel = {
                        viewModel.exportProjectToExcel(project)
                    },
                    contentDescription = "Configuraciones del Proyecto",
                )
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

        AdaptiveMultiAddPickerLayout(
            state = itemPickerState,
            pickerTitle = { "Seleccionar Ítems" },
            pickerSubtitle = { targetModule -> "Módulo: ${targetModule.code} ${targetModule.title}" },
            finishButtonText = "Listo",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            pickerContent = { targetModule ->
                DbItemPickerContent(
                    availableDbs = availableDbs,
                    viewModel = viewModel,
                    onSelectDbItem = { dbSubItem ->
                        val resolvedModule = modules.find { it.moduleId == targetModule.moduleId }
                            ?: modules.firstOrNull()
                        val targetModuleId = resolvedModule?.moduleId ?: ""
                        viewModel.importDbItemToModule(
                            projectId = project.projectId,
                            moduleId = targetModuleId,
                            dbSubItem = dbSubItem
                        )
                        itemPickerState.recordAddition()
                    }
                )
            },
            mainContent = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(displayModules, key = { it.moduleId }) { module ->
                        ModuleCardBlock(
                            module = module,
                            onAddItemClick = { itemPickerState.open(module) },
                            onItemClick = { item -> selectedProjectItem = item },
                            onItemQuantityChange = { item, newQuantity ->
                                viewModel.updateProjectItemUnitPrice(
                                    projectId = project.projectId,
                                    itemId = item.itemId,
                                    quantity = newQuantity,
                                    unitPrice = item.unitPrice
                                )
                            },
                            onReorderItems = { moduleId, reorderedIds ->
                                viewModel.reorderProjectItems(project.projectId, moduleId, reorderedIds)
                            },
                            onDeleteItem = { itemId -> viewModel.deleteItem(project.projectId, itemId) }
                        )
                    }
                }
            }
        )
    }
}

@Composable
fun ModuleCardBlock(
    module: ProjectModule,
    onAddItemClick: () -> Unit,
    onItemClick: (ProjectItem) -> Unit,
    onItemQuantityChange: (ProjectItem, Double) -> Unit,
    onReorderItems: (moduleId: String, reorderedItemIds: List<String>) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var isModuleActiveForDrag by remember(module.moduleId) { mutableStateOf(false) }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onAddItemClick, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "Agregar Ítem",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "${module.code} ${module.title}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${formatDouble(module.totalAmount)} Bs.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Items Table
            if (module.items.isEmpty()) {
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
                        Spacer(modifier = Modifier.width(44.dp))
                        Text("Descripción", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(2.2f))
                        Text("Und", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                        Text("Metrado", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f))
                        Text("P.Unit", fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.9f))
                        Text("Parcial", fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(1.0f))
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    ReorderableColumn(
                        items = module.items,
                        getItemId = { it.itemId },
                        onReordered = { newOrder ->
                            onReorderItems(module.moduleId, newOrder.map { it.itemId })
                        },
                        stateKey = module.moduleId,
                        estimatedRowHeight = 52.dp,
                        onDraggingStateChange = { isModuleActiveForDrag = it },
                        divider = {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    ) { index, item ->
                        SwipeToRevealDeleteBox(
                            onDelete = { onDeleteItem(item.itemId) },
                            enabled = !isAnyItemDragging,
                            deleteContentDescription = "Eliminar ${item.name}",
                        ) {
                            ItemTableRow(
                                item = item,
                                displayIndex = index + 1,
                                isDragging = isDragging,
                                dragHandleModifier = Modifier.reorderableLongPressHandle(minTouchHeight = 36.dp),
                                onClick = { onItemClick(item) },
                                onQuantityChange = { newQuantity -> onItemQuantityChange(item, newQuantity) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val NumericInputRegex = Regex("^\\d*\\.?\\d*$")

@Composable
fun ItemTableRow(
    item: ProjectItem,
    displayIndex: Int,
    isDragging: Boolean,
    dragHandleModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onQuantityChange: (Double) -> Unit,
) {
    val avatarInitial = item.name.trim().take(1).uppercase().ifEmpty { displayIndex.toString() }
    val focusManager = LocalFocusManager.current
    var quantityText by remember(item.itemId) { mutableStateOf(formatDouble(item.quantity)) }
    var isQuantityFocused by remember { mutableStateOf(false) }

    LaunchedEffect(item.quantity) {
        val currentParsed = quantityText.toDoubleOrNull()
        val isIntermediateZero = (quantityText.isEmpty() || quantityText == ".") && item.quantity == 0.0
        if (currentParsed != item.quantity && !isIntermediateZero) {
            quantityText = formatDouble(item.quantity)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular Avatar (similar a DbItemsScreen)
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isDragging) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            val initialColor = if (isDragging) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            }

            if (!item.imagePath.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = item.imagePath,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Text(
                            text = avatarInitial,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = initialColor
                        )
                    }
                )
            } else {
                Text(
                    text = avatarInitial,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = initialColor
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = item.name,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(2.2f)
                .clickable(onClick = onClick)
        )
        Text(text = item.unit, fontSize = 12.sp, modifier = Modifier.weight(0.6f))

        Box(
            modifier = Modifier
                .weight(0.9f)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = quantityText,
                onValueChange = { input ->
                    val normalized = input.replace(',', '.')
                    if (normalized.isEmpty() || NumericInputRegex.matches(normalized)) {
                        quantityText = normalized
                        val parsed = normalized.toDoubleOrNull()
                        if (parsed != null) {
                            onQuantityChange(parsed)
                        } else if (normalized.isEmpty()) {
                            onQuantityChange(0.0)
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (quantityText.isEmpty() || quantityText == ".") {
                            quantityText = formatDouble(item.quantity)
                        }
                        focusManager.clearFocus()
                    }
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = IndustrialShapes.small
                            )
                            .border(
                                width = 1.dp,
                                color = if (isQuantityFocused) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = IndustrialShapes.small
                            )
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        isQuantityFocused = focusState.isFocused
                        if (!focusState.isFocused && (quantityText.isEmpty() || quantityText == ".")) {
                            quantityText = formatDouble(item.quantity)
                        }
                    }
            )
        }

        Box(
            modifier = Modifier.weight(0.9f),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = formatDouble(item.unitPrice),
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .weight(1.0f)
                .then(dragHandleModifier),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = formatDouble(item.totalAmount),
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatDouble(value: Double): String {
    val rounded = (value * 100).toLong() / 100.0
    return rounded.toString()
}
