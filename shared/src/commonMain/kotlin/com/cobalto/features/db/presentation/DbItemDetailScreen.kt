package com.cobalto.features.db.presentation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.apu.presentation.ApuDetailContent
import com.cobalto.features.db.domain.model.DbSubItem
import kotlin.math.abs

@Composable
fun DbItemDetailScreen(
    item: DbSubItem,
    viewModel: DbViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveItem by remember(item.itemId) {
        viewModel.getDbItemById(item.itemId)
    }.collectAsState(initial = item)
    val currentItem = liveItem ?: item

    val loadedResources by remember(item.itemId) {
        viewModel.getApuResourcesForDbItem(item.itemId)
    }.collectAsState(initial = null)

    val loadedIncidenceFormats by remember {
        viewModel.getIncidenceFormatsFlow()
    }.collectAsState(initial = null)

    LaunchedEffect(item.itemId) {
        viewModel.refreshResources()
        viewModel.syncDbItemResources(item.itemId)
    }

    val isCalculationReady = loadedResources != null && loadedIncidenceFormats != null
    val resources = loadedResources.orEmpty()
    val incidenceFormats = loadedIncidenceFormats.orEmpty()

    val calculation = remember(resources, incidenceFormats, isCalculationReady, currentItem.total) {
        ApuCalculator.calculate(
            resources = resources,
            incidenceFormats = incidenceFormats,
            fallbackTotal = if (isCalculationReady) null else currentItem.total
        )
    }

    LaunchedEffect(isCalculationReady, calculation.grandTotal) {
        if (!isCalculationReady) return@LaunchedEffect
        val storedTotal = currentItem.total
        if (storedTotal == null || abs(calculation.grandTotal - storedTotal) > 0.0001) {
            viewModel.updateDbItemTotal(currentItem.itemId, calculation.grandTotal)
        }
    }

    ApuDetailContent(
        title = currentItem.name,
        code = currentItem.code,
        unit = currentItem.unit,
        apuSections = calculation.sections,
        evaluatedIncidences = calculation.evaluatedIncidences,
        grandTotal = calculation.grandTotal,
        onBackClick = onBackClick,
        onQuantityChange = { resourceItem, newQty ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.updateResourceQuantity(
                    itemId = currentItem.itemId,
                    resourceId = resourceItem.code,
                    quantity = newQty
                )
            }
        },
        onDeleteResource = { resourceItem ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.deleteResourceFromDbItem(
                    itemId = currentItem.itemId,
                    resourceId = resourceItem.code
                )
            }
        },
        onAddResourceSelected = { resource ->
            viewModel.addResourceToDbItem(
                itemId = currentItem.itemId,
                resourceId = resource.resourceId,
                quantity = 1.0
            )
        },
        onEditItemMetadata = { newName, newCode, newUnit ->
            viewModel.updateDbItemDetails(
                itemId = currentItem.itemId,
                name = newName,
                code = newCode,
                unit = newUnit
            )
        },
        modifier = modifier
    )
}
