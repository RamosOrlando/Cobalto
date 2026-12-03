package com.cobalto.features.presupuesto.presentation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.apu.presentation.ApuDetailContent
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem

@Composable
fun ProjectItemDetailScreen(
    project: Project,
    item: ProjectItem,
    viewModel: ProjectViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveItem by remember(project.projectId, item.itemId) {
        viewModel.getProjectItemById(project.projectId, item.itemId)
    }.collectAsState(initial = item)
    val currentItem = liveItem ?: item

    val resources by remember(project.projectId, item.itemId) {
        viewModel.getApuResourcesForProjectItem(project.projectId, item.itemId)
    }.collectAsState(initial = emptyList())

    val incidenceFormats by remember(project.projectId) {
        viewModel.getProjectIncidenceFormats(project.projectId)
    }.collectAsState(initial = emptyList())

    LaunchedEffect(item.itemId) {
        viewModel.refreshResources()
    }

    val calculation = remember(resources, incidenceFormats, currentItem.unitPrice) {
        ApuCalculator.calculate(
            resources = resources,
            incidenceFormats = incidenceFormats,
            sortByOrderIndex = true,
            fallbackTotal = currentItem.unitPrice
        )
    }

    LaunchedEffect(calculation.grandTotal) {
        if (calculation.grandTotal >= 0.0 && calculation.grandTotal != currentItem.unitPrice) {
            viewModel.updateProjectItemUnitPrice(
                projectId = project.projectId,
                itemId = currentItem.itemId,
                quantity = currentItem.quantity,
                unitPrice = calculation.grandTotal
            )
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
                viewModel.addResourceToProjectItem(
                    projectId = project.projectId,
                    itemId = currentItem.itemId,
                    resourceId = resourceItem.code,
                    quantity = newQty
                )
            }
        },
        onDeleteResource = { resourceItem ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.deleteResourceFromProjectItem(
                    projectId = project.projectId,
                    itemId = currentItem.itemId,
                    resourceId = resourceItem.code
                )
            }
        },
        onAddResourceSelected = { resource ->
            viewModel.addResourceToProjectItem(
                projectId = project.projectId,
                itemId = currentItem.itemId,
                resourceId = resource.resourceId,
                quantity = 1.0
            )
        },
        onReorderResources = { reorderedItems ->
            val reorderedResourceIds = reorderedItems.mapNotNull { it.code }.filter { it.isNotBlank() }
            if (reorderedResourceIds.isNotEmpty()) {
                viewModel.reorderProjectItemResources(
                    projectId = project.projectId,
                    itemId = currentItem.itemId,
                    reorderedResourceIds = reorderedResourceIds
                )
            }
        },
        onEditItemMetadata = { newName, newCode, newUnit ->
            viewModel.updateProjectItemDetails(
                projectId = project.projectId,
                itemId = currentItem.itemId,
                name = newName,
                code = newCode,
                unit = newUnit
            )
        },
        modifier = modifier
    )
}
