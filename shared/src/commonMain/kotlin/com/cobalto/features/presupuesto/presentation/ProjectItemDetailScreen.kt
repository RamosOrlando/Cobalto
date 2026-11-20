package com.cobalto.features.presupuesto.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cobalto.core.common.util.pdf.PdfGenerator
import com.cobalto.features.apu.domain.model.ApuCategorySection
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.presentation.ApuDetailContent
import com.cobalto.features.incidence_format.domain.util.ApuIncidenceCalculator
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem
import com.cobalto.features.resource.domain.repository.ResourceRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectItemDetailScreen(
    project: Project,
    item: ProjectItem,
    viewModel: ProjectViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    resourceRepository: ResourceRepository = koinInject()
) {
    var allDynamicResources by remember { mutableStateOf<List<ApuResourceItem>>(emptyList()) }

    val incidenceFormats by viewModel.getProjectIncidenceFormats(project.projectId).collectAsState(initial = emptyList())

    LaunchedEffect(item.itemId) {
        launch {
            runCatching { resourceRepository.refreshResources() }
        }

        viewModel.getApuResourcesForProjectItem(project.projectId, item.itemId).collectLatest { resources ->
            allDynamicResources = resources
        }
    }

    val materialsList = remember(allDynamicResources) {
        allDynamicResources.filter { it.sectionId != "Labor-Labor" && it.sectionId != "Equipment-Equipment" }
    }

    val manoDeObraList = remember(allDynamicResources) {
        allDynamicResources.filter { it.sectionId == "Labor-Labor" }
    }

    val equiposList = remember(allDynamicResources) {
        allDynamicResources.filter { it.sectionId == "Equipment-Equipment" }
    }

    val apuSections = remember(materialsList, manoDeObraList, equiposList) {
        listOf(
            ApuCategorySection(number = "1.-", title = "MATERIALES", items = materialsList),
            ApuCategorySection(number = "2.-", title = "MANO DE OBRA", items = manoDeObraList),
            ApuCategorySection(number = "3.-", title = "EQUIPO, MAQUINARIA Y HERRAMIENTAS", items = equiposList)
        )
    }

    val evaluatedIncidences = remember(apuSections, incidenceFormats) {
        val matSubtotal = apuSections.find { it.title == "MATERIALES" }?.subtotal ?: 0.0
        val moSubtotal = apuSections.find { it.title == "MANO DE OBRA" }?.subtotal ?: 0.0
        val eqSubtotal = apuSections.find { it.title == "EQUIPO, MAQUINARIA Y HERRAMIENTAS" }?.subtotal ?: 0.0

        ApuIncidenceCalculator.calculateIncidences(
            subtotalMaterials = matSubtotal,
            subtotalLabor = moSubtotal,
            subtotalEquipment = eqSubtotal,
            incidences = incidenceFormats
        )
    }

    val grandTotal = remember(apuSections, evaluatedIncidences, item.unitPrice) {
        val finalIncidence = evaluatedIncidences.find {
            it.incidence.codigo.uppercase() == "T-PU" || it.incidence.incidenceId.uppercase() == "M"
        } ?: evaluatedIncidences.lastOrNull()

        val calculatedPU = finalIncidence?.calculatedValue ?: apuSections.sumOf { it.subtotal }
        if (calculatedPU > 0.0) calculatedPU else item.unitPrice
    }

    // Persist grandTotal directly into project's item unitPrice
    LaunchedEffect(grandTotal) {
        if (grandTotal >= 0.0 && grandTotal != item.unitPrice) {
            viewModel.updateProjectItemUnitPrice(project.projectId, item.itemId, item.quantity, grandTotal)
        }
    }

    ApuDetailContent(
        title = item.name,
        code = item.code,
        unit = item.unit,
        apuSections = apuSections,
        evaluatedIncidences = evaluatedIncidences,
        grandTotal = grandTotal,
        onBackClick = onBackClick,
        onQuantityChange = { resourceItem, newQty ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.addResourceToProjectItem(
                    projectId = project.projectId,
                    itemId = item.itemId,
                    resourceId = resourceItem.code,
                    quantity = newQty
                )
            }
        },
        onDeleteResource = { resourceItem ->
            if (!resourceItem.code.isNullOrEmpty()) {
                viewModel.deleteResourceFromProjectItem(
                    projectId = project.projectId,
                    itemId = item.itemId,
                    resourceId = resourceItem.code
                )
            }
        },
        onAddResourceSelected = { resource ->
            viewModel.addResourceToProjectItem(
                projectId = project.projectId,
                itemId = item.itemId,
                resourceId = resource.resourceId,
                quantity = 1.0
            )
        },
        modifier = modifier
    )
}
