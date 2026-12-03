package com.cobalto.features.presupuesto.domain.repository

import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceSummaryItem
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem
import com.cobalto.features.presupuesto.domain.model.ProjectModule
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun getAllProjects(): Flow<List<Project>>
    suspend fun createProject(name: String, description: String?): Result<Project>
    suspend fun deleteProject(projectId: String)

    fun getModulesForProject(projectId: String): Flow<List<ProjectModule>>
    suspend fun addModule(projectId: String, code: String, title: String)
    suspend fun deleteModule(projectId: String, moduleId: String)

    suspend fun addItem(
        projectId: String,
        moduleId: String,
        code: String?,
        name: String,
        unit: String,
        quantity: Double,
        unitPrice: Double,
        dbId: String? = null,
        imagePath: String? = null
    )
    fun getProjectItemById(projectId: String, itemId: String): Flow<ProjectItem?>
    suspend fun updateItemDetails(projectId: String, itemId: String, name: String, code: String?, unit: String)
    suspend fun updateItemQuantityAndPrice(projectId: String, itemId: String, quantity: Double, unitPrice: Double)
    suspend fun deleteItem(projectId: String, itemId: String)
    suspend fun reorderProjectItems(projectId: String, moduleId: String, reorderedItemIds: List<String>)

    fun getProjectTotalAmount(projectId: String): Flow<Double>
    suspend fun importDbItemToModule(projectId: String, moduleId: String, dbSubItem: com.cobalto.features.db.domain.model.DbSubItem)
    fun getProjectIncidenceFormats(projectId: String): Flow<List<com.cobalto.features.incidence_format.domain.model.IncidenceFormat>>
    suspend fun saveProjectIncidenceFormats(projectId: String, formats: List<com.cobalto.features.incidence_format.domain.model.IncidenceFormat>)

    fun getApuResourcesForProjectItem(projectId: String, itemId: String): Flow<List<ApuResourceItem>>
    fun getProjectResourcesSummary(projectId: String): Flow<List<ResourceSummaryItem>>
    suspend fun updateProjectResourceUnitPrice(projectId: String, resourceId: String, unitPrice: Double)
    suspend fun addResourceToProjectItem(projectId: String, itemId: String, resourceId: String, quantity: Double)
    suspend fun deleteResourceFromProjectItem(projectId: String, itemId: String, resourceId: String)
    suspend fun reorderProjectItemResources(projectId: String, itemId: String, reorderedResourceIds: List<String>)
}
