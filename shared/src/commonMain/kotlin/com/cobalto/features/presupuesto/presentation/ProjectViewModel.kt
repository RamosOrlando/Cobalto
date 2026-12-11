package com.cobalto.features.presupuesto.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cobalto.core.common.util.excel.BudgetExcelExporter
import com.cobalto.core.common.util.excel.BudgetExportData
import com.cobalto.core.common.util.excel.BudgetExportItem
import com.cobalto.core.common.util.excel.BudgetExportModule
import com.cobalto.core.common.util.excel.BudgetExportResult
import com.cobalto.core.common.util.getCurrentDateStr
import com.cobalto.core.domain.util.ItemMetadataValidator
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.db.domain.model.DbItem
import com.cobalto.features.db.domain.model.DbSubItem
import com.cobalto.features.db.domain.repository.DbRepository
import com.cobalto.features.decimal_format.domain.model.DecimalFormat
import com.cobalto.features.decimal_format.domain.repository.DecimalFormatRepository
import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectModule
import com.cobalto.features.presupuesto.domain.repository.ProjectRepository
import com.cobalto.features.resource.domain.repository.ResourceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BudgetExportUiState {
    data object Idle : BudgetExportUiState
    data object Exporting : BudgetExportUiState
    data class Success(val filePath: String) : BudgetExportUiState
    data class Error(val message: String) : BudgetExportUiState
}

class ProjectViewModel(
    private val projectRepository: ProjectRepository,
    private val dbRepository: DbRepository,
    private val resourceRepository: ResourceRepository,
    private val decimalFormatRepository: DecimalFormatRepository,
    private val budgetExcelExporter: BudgetExcelExporter,
) : ViewModel() {

    private val pendingResourcePriceJobs = mutableMapOf<String, Job>()

    private val _exportUiState = MutableStateFlow<BudgetExportUiState>(BudgetExportUiState.Idle)
    val exportUiState: StateFlow<BudgetExportUiState> = _exportUiState.asStateFlow()

    init {
        refreshDbData()
    }

    fun refreshDbData() {
        viewModelScope.launch {
            runCatching {
                decimalFormatRepository.refreshDecimalFormats()
            }
            runCatching {
                dbRepository.syncDbs()
                dbRepository.getDbs().first().forEach { db ->
                    dbRepository.syncDbItems(db.dbId)
                }
            }
        }
    }

    fun syncDbItemsForDb(dbId: String) {
        viewModelScope.launch {
            runCatching {
                dbRepository.syncDbItems(dbId)
            }
        }
    }

    val projects: StateFlow<List<Project>> = projectRepository.getAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val availableDbs: StateFlow<List<DbItem>> = dbRepository.getDbs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val decimalFormats: StateFlow<List<DecimalFormat>> = decimalFormatRepository.getDecimalFormatsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _showCreateDialog = MutableStateFlow(false)
    val showCreateDialog: StateFlow<Boolean> = _showCreateDialog.asStateFlow()

    fun onShowCreateDialog() {
        _showCreateDialog.value = true
    }

    fun onDismissCreateDialog() {
        _showCreateDialog.value = false
    }

    fun saveDecimalFormatsLocally(formats: List<DecimalFormat>) {
        viewModelScope.launch {
            decimalFormatRepository.saveDecimalFormatsLocally(formats)
        }
    }

    fun createProject(name: String, description: String?) {
        viewModelScope.launch {
            projectRepository.createProject(name, description)
            _showCreateDialog.value = false
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }

    fun getModulesForProject(projectId: String): Flow<List<ProjectModule>> {
        return projectRepository.getModulesForProject(projectId)
    }

    fun getProjectTotalAmount(projectId: String): Flow<Double> {
        return projectRepository.getProjectTotalAmount(projectId)
    }

    fun addModule(projectId: String, code: String, title: String) {
        viewModelScope.launch {
            projectRepository.addModule(projectId, code, title)
        }
    }

    fun deleteModule(projectId: String, moduleId: String) {
        viewModelScope.launch {
            projectRepository.deleteModule(projectId, moduleId)
        }
    }

    fun getDbItems(dbId: String): Flow<List<DbSubItem>> {
        return dbRepository.getDbItems(dbId)
    }

    fun getAllDbItems(): Flow<List<DbSubItem>> {
        return dbRepository.getAllDbItems()
    }

    fun importDbItemToModule(projectId: String, moduleId: String, dbSubItem: DbSubItem) {
        viewModelScope.launch {
            projectRepository.importDbItemToModule(projectId, moduleId, dbSubItem)
        }
    }

    fun addItem(
        projectId: String,
        moduleId: String,
        code: String?,
        name: String,
        unit: String,
        quantity: Double,
        unitPrice: Double,
        dbId: String? = null,
        imagePath: String? = null
    ) {
        val valid = ItemMetadataValidator.validateAndTrim(name, code, unit).data ?: return

        viewModelScope.launch {
            projectRepository.addItem(
                projectId = projectId,
                moduleId = moduleId,
                code = valid.code,
                name = valid.name,
                unit = valid.unit,
                quantity = quantity,
                unitPrice = unitPrice,
                dbId = dbId,
                imagePath = imagePath
            )
        }
    }

    fun deleteItem(projectId: String, itemId: String) {
        viewModelScope.launch {
            projectRepository.deleteItem(projectId, itemId)
        }
    }

    fun reorderProjectItems(projectId: String, moduleId: String, reorderedItemIds: List<String>) {
        viewModelScope.launch {
            projectRepository.reorderProjectItems(projectId, moduleId, reorderedItemIds)
        }
    }

    fun getProjectIncidenceFormats(projectId: String): Flow<List<IncidenceFormat>> {
        return projectRepository.getProjectIncidenceFormats(projectId)
    }

    fun saveProjectIncidenceFormats(projectId: String, formats: List<IncidenceFormat>) {
        viewModelScope.launch {
            projectRepository.saveProjectIncidenceFormats(projectId, formats)
            recalculateAllProjectItemTotals(projectId, formats)
        }
    }

    private suspend fun recalculateAllProjectItemTotals(
        projectId: String,
        incidences: List<IncidenceFormat>,
    ) {
        runCatching {
            val modules = projectRepository.getModulesForProject(projectId).first()
            modules.flatMap { it.items }.forEach { projectItem ->
                val resources = projectRepository.getApuResourcesForProjectItem(projectId, projectItem.itemId).first()
                if (resources.isNotEmpty()) {
                    val calculation = ApuCalculator.calculate(
                        resources = resources,
                        incidenceFormats = incidences,
                        sortByOrderIndex = true,
                        fallbackTotal = projectItem.unitPrice,
                    )
                    projectRepository.updateItemQuantityAndPrice(
                        projectId = projectId,
                        itemId = projectItem.itemId,
                        quantity = projectItem.quantity,
                        unitPrice = calculation.grandTotal,
                    )
                }
            }
        }
    }

    fun getApuResourcesForProjectItem(projectId: String, itemId: String): Flow<List<com.cobalto.features.apu.domain.model.ApuResourceItem>> {
        return projectRepository.getApuResourcesForProjectItem(projectId, itemId)
    }

    fun getProjectResourcesSummary(projectId: String): Flow<List<com.cobalto.features.apu.domain.model.ResourceSummaryItem>> {
        return projectRepository.getProjectResourcesSummary(projectId)
    }

    fun updateProjectResourceUnitPrice(projectId: String, resourceId: String, unitPrice: Double) {
        val jobKey = "${projectId}_${resourceId}"
        pendingResourcePriceJobs[jobKey]?.cancel()
        pendingResourcePriceJobs[jobKey] = viewModelScope.launch {
            projectRepository.updateProjectResourceUnitPrice(projectId, resourceId, unitPrice)
            pendingResourcePriceJobs.remove(jobKey)
        }
    }

    fun addResourceToProjectItem(projectId: String, itemId: String, resourceId: String, quantity: Double) {
        viewModelScope.launch {
            projectRepository.addResourceToProjectItem(projectId, itemId, resourceId, quantity)
        }
    }

    fun deleteResourceFromProjectItem(projectId: String, itemId: String, resourceId: String) {
        viewModelScope.launch {
            projectRepository.deleteResourceFromProjectItem(projectId, itemId, resourceId)
        }
    }

    fun reorderProjectItemResources(projectId: String, itemId: String, reorderedResourceIds: List<String>) {
        viewModelScope.launch {
            projectRepository.reorderProjectItemResources(projectId, itemId, reorderedResourceIds)
        }
    }

    fun refreshResources() {
        viewModelScope.launch {
            runCatching { resourceRepository.refreshResources() }
        }
    }

    fun getProjectItemById(projectId: String, itemId: String): Flow<com.cobalto.features.presupuesto.domain.model.ProjectItem?> {
        return projectRepository.getProjectItemById(projectId, itemId)
    }

    fun updateProjectItemDetails(
        projectId: String,
        itemId: String,
        name: String,
        code: String?,
        unit: String
    ) {
        val valid = ItemMetadataValidator.validateAndTrim(name, code, unit).data ?: return

        viewModelScope.launch {
            projectRepository.updateItemDetails(projectId, itemId, valid.name, valid.code, valid.unit)
        }
    }

    fun updateProjectItemUnitPrice(projectId: String, itemId: String, quantity: Double, unitPrice: Double) {
        viewModelScope.launch {
            projectRepository.updateItemQuantityAndPrice(projectId, itemId, quantity, unitPrice)
        }
    }

    fun exportProjectToExcel(project: Project) {
        if (_exportUiState.value is BudgetExportUiState.Exporting) return
        viewModelScope.launch {
            _exportUiState.value = BudgetExportUiState.Exporting
            val modules = runCatching {
                projectRepository.getModulesForProject(project.projectId).first()
            }.getOrElse { error ->
                _exportUiState.value = BudgetExportUiState.Error(
                    error.message ?: "No se pudieron obtener los ítems del presupuesto",
                )
                return@launch
            }

            val grandTotal = modules.sumOf { it.totalAmount }
            val exportData = BudgetExportData(
                projectName = project.name,
                description = project.description,
                exportDate = getCurrentDateStr(),
                modules = modules.map { module ->
                    BudgetExportModule(
                        code = module.code,
                        title = module.title,
                        totalAmount = module.totalAmount,
                        items = module.items.map { item ->
                            BudgetExportItem(
                                code = item.code,
                                description = item.name,
                                unit = item.unit,
                                quantity = item.quantity,
                                unitPrice = item.unitPrice,
                                totalAmount = item.totalAmount,
                            )
                        },
                    )
                },
                grandTotal = grandTotal,
            )

            when (val result = budgetExcelExporter.exportBudget(exportData)) {
                is BudgetExportResult.Success -> {
                    _exportUiState.value = BudgetExportUiState.Success(result.filePath)
                }
                BudgetExportResult.Cancelled -> {
                    _exportUiState.value = BudgetExportUiState.Idle
                }
                is BudgetExportResult.Error -> {
                    _exportUiState.value = BudgetExportUiState.Error(result.message)
                }
            }
        }
    }

    fun clearExportState() {
        _exportUiState.value = BudgetExportUiState.Idle
    }
}
