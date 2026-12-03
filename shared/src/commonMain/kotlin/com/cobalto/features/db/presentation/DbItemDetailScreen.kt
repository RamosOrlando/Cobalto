package com.cobalto.features.db.presentation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.apu.presentation.ApuDetailContent
import com.cobalto.features.db.domain.model.DbSubItem

@Composable
fun DbItemDetailScreen(
    item: DbSubItem,
    viewModel: DbViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources by remember(item.itemId) {
        viewModel.getApuResourcesForDbItem(item.itemId)
    }.collectAsState(initial = emptyList())

    val incidenceFormats by viewModel.incidenceFormats.collectAsState()

    LaunchedEffect(item.itemId) {
        viewModel.refreshResources()
        viewModel.syncDbItemResources(item.itemId)
    }

    val calculation = remember(resources, incidenceFormats) {
        ApuCalculator.calculate(
            resources = resources,
            incidenceFormats = incidenceFormats
        )
    }

    LaunchedEffect(calculation.grandTotal) {
        if (calculation.grandTotal >= 0.0) {
            viewModel.updateDbItemTotal(item.itemId, calculation.grandTotal)
        }
    }

    ApuDetailContent(
        title = item.name,
        code = item.code,
        unit = item.unit,
        apuSections = calculation.sections,
        evaluatedIncidences = calculation.evaluatedIncidences,
        grandTotal = calculation.grandTotal,
        onBackClick = onBackClick,
        onQuantityChange = { resourceItem, newQty ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.addResourceToDbItem(
                    itemId = item.itemId,
                    resourceId = resourceItem.code,
                    quantity = newQty
                )
            }
        },
        onDeleteResource = { resourceItem ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.deleteResourceFromDbItem(
                    itemId = item.itemId,
                    resourceId = resourceItem.code
                )
            }
        },
        onAddResourceSelected = { resource ->
            viewModel.addResourceToDbItem(
                itemId = item.itemId,
                resourceId = resource.resourceId,
                quantity = 1.0
            )
        },
        modifier = modifier
    )
}
