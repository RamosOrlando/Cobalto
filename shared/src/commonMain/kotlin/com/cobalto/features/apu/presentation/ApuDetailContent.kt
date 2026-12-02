package com.cobalto.features.apu.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.common.domain.model.Resource
import com.cobalto.core.domain.util.ResultState
import com.cobalto.core.presentation.components.AdaptiveMultiAddPickerLayout
import com.cobalto.core.presentation.components.SwipeToRevealDeleteBox
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.apu.domain.model.ApuCategorySection
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.incidence_format.domain.util.EvaluatedIncidence
import com.cobalto.features.maker.data.remote.MakerRemoteDataSource
import com.cobalto.features.resource.domain.model.ResourceWithPrices
import com.cobalto.features.resource.domain.repository.ResourceRepository
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    modifier: Modifier = Modifier
) {
    var activeFilterType by remember { mutableStateOf<ResourceFilterType?>(null) }
    var addedCount by remember { mutableIntStateOf(0) }
    val existingResourceIds = remember(apuSections) {
        apuSections.flatMap { it.items }.mapNotNull { it.code }.toSet()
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
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        AdaptiveMultiAddPickerLayout(
            isPickerVisible = activeFilterType != null,
            pickerTitle = activeFilterType?.panelTitle() ?: "",
            pickerSubtitle = "Selecciona los recursos que deseas agregar.",
            addedCount = addedCount,
            finishButtonText = "Listo",
            onFinishPicker = {
                activeFilterType = null
                addedCount = 0
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            pickerContent = {
                activeFilterType?.let { filterType ->
                    AddResourcePanelContent(
                        filterType = filterType,
                        existingResourceIds = existingResourceIds,
                        onResourceSelected = { resource ->
                            addedCount++
                            onAddResourceSelected(resource)
                        }
                    )
                }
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
                            // Header Row
                            ApuTableHeaderRow()

                            HorizontalDivider(thickness = 2.dp, color = Color.Black)

                            // Render Each APU Section
                            apuSections.forEach { section ->
                                val filterType = when (section.title) {
                                    "MATERIALES" -> ResourceFilterType.MATERIALS
                                    "MANO DE OBRA" -> ResourceFilterType.LABOR
                                    "EQUIPO, MAQUINARIA Y HERRAMIENTAS" -> ResourceFilterType.EQUIPMENT
                                    else -> null
                                }

                                ApuSectionBlock(
                                    section = section,
                                    onAddClick = if (filterType != null) {
                                        {
                                            if (activeFilterType != filterType) {
                                                addedCount = 0
                                            }
                                            activeFilterType = filterType
                                        }
                                    } else null,
                                    onQuantityChange = onQuantityChange,
                                    onDeleteResource = onDeleteResource
                                )
                                HorizontalDivider(thickness = 1.5.dp, color = Color.Black)
                            }

                            // Incidencias / Indirect Costs Section
                            if (evaluatedIncidences.any { it.incidence.isVisible && it.incidence.formula.trim() != "1" }) {
                                ApuIncidenciasBlock(evaluatedIncidences = evaluatedIncidences)
                                HorizontalDivider(thickness = 2.dp, color = Color.Black)
                            }

                            // Total Summary Row
                            ApuGrandTotalRow(grandTotal = grandTotal)
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun ApuTableHeaderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Descripción", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(3.0f))
        Text("Unidad", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
        Text("Rend.", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
        Text("P.Unit", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
        Text("Total", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
    }
}

@Composable
fun ApuSectionBlock(
    section: ApuCategorySection,
    onAddClick: (() -> Unit)?,
    onQuantityChange: (ApuResourceItem, Double) -> Unit,
    onDeleteResource: (ApuResourceItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${section.number} ${section.title}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (onAddClick != null) {
                IconButton(onClick = onAddClick, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Agregar Insumo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        section.items.forEachIndexed { index, resourceItem ->
            key(resourceItem.code ?: "${section.title}_$index") {
                ApuResourceRow(
                    item = resourceItem,
                    onQuantityChange = { newQty -> onQuantityChange(resourceItem, newQty) },
                    onDelete = { onDeleteResource(resourceItem) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        // Section Subtotal Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "SUBTOTAL ${section.title}: ",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${formatNumber(section.subtotal)} Bs.",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun ApuResourceRow(
    item: ApuResourceItem,
    onQuantityChange: (Double) -> Unit,
    onDelete: () -> Unit
) {
    var qtyText by remember(item.quantity) { mutableStateOf(item.quantity.toString()) }

    SwipeToRevealDeleteBox(
        onDelete = onDelete,
        deleteContentDescription = "Eliminar ${item.description}",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = item.description, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(3.0f))
            Text(text = item.unit, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))

            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = qtyText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                            qtyText = input
                            val parsed = input.toDoubleOrNull() ?: 0.0
                            onQuantityChange(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surface,
                            shape = IndustrialShapes.small
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = IndustrialShapes.small
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }

            Text(text = formatNumber(item.unitPrice), fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
            Text(text = formatNumber(item.totalPrice), fontSize = 11.sp, textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f))
        }
    }
}

@Composable
fun ApuIncidenciasBlock(
    evaluatedIncidences: List<EvaluatedIncidence>,
    initiallyExpanded: Boolean = false
) {
    val visibleIncidences = remember(evaluatedIncidences) {
        evaluatedIncidences.filter { it.incidence.isVisible && it.incidence.formula.trim() != "1" }
    }

    if (visibleIncidences.isEmpty()) return

    var isExpanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "incidenciasChevronRotation"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                .clickable { isExpanded = !isExpanded }
                .padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "INCIDENCIAS Y COSTOS INDIRECTOS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Ocultar incidencias" else "Ver incidencias",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                visibleIncidences.forEachIndexed { index, item ->
                    val isFinalRow = index == visibleIncidences.lastIndex || item.incidence.codigo.uppercase() == "T-PU"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isFinalRow) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else Color.Transparent
                            )
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = item.incidence.name,
                                fontWeight = if (isFinalRow) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = if (isFinalRow) 13.sp else 12.sp,
                                color = if (isFinalRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (item.incidence.percent > 0.0 && item.incidence.percent < 100.0)
                                    "Fórmula: ${item.incidence.formula} (${item.incidence.percent}%)"
                                else
                                    "Fórmula: ${item.incidence.formula}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "${formatNumber(item.calculatedValue)} Bs.",
                            fontWeight = if (isFinalRow) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = if (isFinalRow) 14.sp else 12.sp,
                            color = if (isFinalRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (index < visibleIncidences.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ApuGrandTotalRow(grandTotal: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "PRECIO UNITARIO TOTAL (APU):",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = "${formatNumber(grandTotal)} Bs.",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun ResourceFilterType.panelTitle(): String = when (this) {
    ResourceFilterType.MATERIALS -> "Agregar Material"
    ResourceFilterType.LABOR -> "Agregar Mano de Obra"
    ResourceFilterType.EQUIPMENT -> "Agregar Equipo / Maquinaria"
}

@Composable
fun AddResourcePanelContent(
    filterType: ResourceFilterType,
    onResourceSelected: (Resource) -> Unit,
    modifier: Modifier = Modifier,
    existingResourceIds: Set<String> = emptySet(),
    resourceRepository: ResourceRepository = koinInject(),
    makerRemoteDataSource: MakerRemoteDataSource = koinInject()
) {
    var searchQuery by remember { mutableStateOf("") }
    var resourcesList by remember { mutableStateOf<List<ResourceWithPrices>>(emptyList()) }
    var makersMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }

    fun filterResources(list: List<ResourceWithPrices>): List<ResourceWithPrices> {
        return when (filterType) {
            ResourceFilterType.MATERIALS -> list.filter {
                it.resource.sectionId != "Equipment-Equipment" && it.resource.sectionId != "Labor-Labor"
            }
            ResourceFilterType.LABOR -> list.filter {
                it.resource.sectionId == "Labor-Labor"
            }
            ResourceFilterType.EQUIPMENT -> list.filter {
                it.resource.sectionId == "Equipment-Equipment"
            }
        }
    }

    LaunchedEffect(filterType) {
        launch {
            runCatching {
                val remoteMakers = makerRemoteDataSource.getMakers()
                makersMap = remoteMakers.associate { it.makerId to it.name }
            }
        }

        launch {
            runCatching { resourceRepository.refreshResources() }
        }

        resourceRepository.getResourcesFlow().collect { result ->
            if (result is ResultState.Success) {
                val filteredLocal = filterResources(result.data)
                resourcesList = filteredLocal
                isLoading = false
            } else if (result is ResultState.Error && resourcesList.isEmpty()) {
                isLoading = false
            }
        }
    }

    val filteredResources = remember(resourcesList, searchQuery, makersMap) {
        if (searchQuery.isBlank()) {
            resourcesList
        } else {
            resourcesList.filter { item ->
                val makerName = makersMap[item.resource.makerId] ?: item.maker.name
                item.resource.name.contains(searchQuery, ignoreCase = true) ||
                        item.resource.unit.contains(searchQuery, ignoreCase = true) ||
                        makerName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {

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

        if (isLoading && filteredResources.isEmpty()) {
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
                        ?: item.prices.firstOrNull()?.priceHistory?.price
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
                                    text = "${formatNumber(displayPrice)} Bs.",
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

private fun formatNumber(value: Double): String {
    val rounded = (value * 100.0).roundToInt() / 100.0
    return rounded.toString()
}
