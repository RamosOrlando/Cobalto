package com.cobalto.features.presupuesto.data.repository

import com.cobalto.core.common.util.getCurrentIsoDate
import com.cobalto.core.common.util.randomUUID
import com.cobalto.core.database.ProjectDatabase
import com.cobalto.core.database.ProjectDatabaseManager
import com.cobalto.core.database.db_item_resource.DbItemResourceDao
import com.cobalto.core.database.project.ProjectDao
import com.cobalto.core.database.project.ProjectEntity
import com.cobalto.core.database.project.ProjectIncidenceFormatEntity
import com.cobalto.core.database.project.ProjectItemEntity
import com.cobalto.core.database.project.ProjectItemResourceEntity
import com.cobalto.core.database.project.ProjectModuleEntity
import com.cobalto.core.database.project.ProjectResourceEntity
import com.cobalto.core.database.resource.ResourceDao
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.apu.domain.model.ResourceSummaryItem
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.db.domain.model.DbSubItem
import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.presupuesto.domain.model.Project
import com.cobalto.features.presupuesto.domain.model.ProjectItem
import com.cobalto.features.presupuesto.domain.model.ProjectModule
import com.cobalto.features.presupuesto.domain.repository.ProjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class ProjectRepositoryImpl(
    private val projectDao: ProjectDao,
    private val resourceDao: ResourceDao,
    private val dbItemResourceDao: DbItemResourceDao,
    private val projectDatabaseManager: ProjectDatabaseManager
) : ProjectRepository {

    private suspend fun getProjectDatabase(projectId: String): ProjectDatabase {
        val project = projectDao.getProjectById(projectId)
        val filePath = project?.filePath ?: "projects/$projectId.db"
        return projectDatabaseManager.getDatabaseForFile(filePath)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAllProjects(): Flow<List<Project>> {
        return projectDao.getAllProjects().flatMapLatest { entities ->
            if (entities.isEmpty()) {
                flowOf(emptyList())
            } else {
                val projectFlows = entities.map { entity ->
                    flow {
                        val baseProject = Project(
                            projectId = entity.projectId,
                            name = entity.name,
                            description = entity.description,
                            filePath = entity.filePath,
                            createdAt = entity.createdAt,
                            updatedAt = entity.updatedAt,
                            totalAmount = entity.totalAmount
                        )
                        val projectDb = runCatching {
                            projectDatabaseManager.getDatabaseForFile(entity.filePath)
                        }.getOrNull()

                        if (projectDb == null) {
                            emit(baseProject)
                        } else {
                            emitAll(
                                combine(
                                    projectDb.projectModuleDao().getModuleCountForProject(entity.projectId),
                                    projectDb.projectItemDao().getItemCount()
                                ) { moduleCount, itemCount ->
                                    baseProject.copy(
                                        moduleCount = moduleCount,
                                        itemCount = itemCount
                                    )
                                }.catch { emit(baseProject) }
                            )
                        }
                    }
                }
                combine(projectFlows) { it.toList() }
            }
        }
    }

    override suspend fun createProject(name: String, description: String?): Result<Project> {
        return runCatching {
            val projectId = randomUUID()
            val now = getCurrentIsoDate()
            val safeFileName = name.lowercase().replace(Regex("[^a-z0-9_]"), "_")
            val fileName = "${safeFileName}_${projectId.take(8)}.db"
            val filePath = "projects/$fileName"

            val entity = ProjectEntity(
                projectId = projectId,
                name = name.trim(),
                description = description?.trim(),
                filePath = filePath,
                createdAt = now,
                updatedAt = now,
                totalAmount = 0.0
            )

            projectDao.insertProject(entity)

            // Connect to per-project autonomous SQLite .db file
            val projectDb = projectDatabaseManager.getDatabaseForFile(filePath)

            // Store project metadata inside the project's own .db file so it is self-contained
            projectDb.projectDao().insertProject(entity)

            // Insert default module M01 PRESUPUESTO in this project's .db file
            val defaultModule = ProjectModuleEntity(
                moduleId = randomUUID(),
                projectId = projectId,
                code = "M01",
                title = "PRESUPUESTO",
                orderIndex = 0
            )
            projectDb.projectModuleDao().insertModule(defaultModule)

            // Insert default project incidence formats in this project's .db file
            val defaultIncidences = listOf(
                ProjectIncidenceFormatEntity("A", projectId, "SUBT-MAT", "SUBTOTAL MATERIALES", 100.0, "1", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("B", projectId, "SUBT-MO", "SUBTOTAL MANO DE OBRA", 100.0, "1", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("C", projectId, "SUBT-HE", "SUBTOTAL HERRAMIENTAS Y EQUIPO", 100.0, "1", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("D", projectId, "T-MAT", "TOTAL MATERIALES", 100.0, "A", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("E", projectId, "CS", "CARGAS SOCIALES", 55.0, "B", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("F", projectId, "IVA", "IMPUESTOS IVA MANO DE OBRA", 14.94, "B+E", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("G", projectId, "T-MO", "TOTAL MANO DE OBRA", 100.0, "B+E+F", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("H", projectId, "HM", "HERRAMIENTAS MENORES", 5.0, "C", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("I", projectId, "T-HE", "TOTAL HERRAMIENTAS Y EQUIPOS", 100.0, "C+H", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("J", projectId, "GGA", "GASTOS GENERALES Y ADMINISTRATIVOS", 10.0, "D+G+I", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("K", projectId, "UTIL", "UTILIDAD", 10.0, "D+G+I+J", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("L", projectId, "IT", "IMPUESTO A LAS TRANSACCIONES", 3.09, "D+G+I+J+K", "PU-PARCIAL", true),
                ProjectIncidenceFormatEntity("M", projectId, "T-PU", "TOTAL PRECIO UNITARIO", 100.0, "D+G+I+J+K+L", "PU-PARCIAL", true)
            )
            projectDb.projectIncidenceFormatDao().insertIncidenceFormats(defaultIncidences)

            Project(
                projectId = entity.projectId,
                name = entity.name,
                description = entity.description,
                filePath = entity.filePath,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                totalAmount = entity.totalAmount
            )
        }
    }

    override suspend fun deleteProject(projectId: String) {
        val project = projectDao.getProjectById(projectId)
        projectDao.deleteProject(projectId)
        if (project != null) {
            projectDatabaseManager.deleteProjectDatabaseFile(project.filePath)
        }
    }

    override fun getModulesForProject(projectId: String): Flow<List<ProjectModule>> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(
                combine(
                    projectDb.projectModuleDao().getModulesForProject(projectId),
                    projectDb.projectItemDao().getAllItems()
                ) { modules, items ->
                    val firstModuleId = modules.firstOrNull()?.moduleId
                    val itemsByModule = items.groupBy { item ->
                        if (modules.any { it.moduleId == item.moduleId }) item.moduleId else (firstModuleId ?: item.moduleId)
                    }
                    modules.map { mod ->
                        val moduleItems = (itemsByModule[mod.moduleId] ?: emptyList())
                            .sortedBy { it.orderIndex }
                            .map { itemEntity ->
                                ProjectItem(
                                    itemId = itemEntity.itemId,
                                    moduleId = itemEntity.moduleId,
                                    name = itemEntity.name,
                                    unit = itemEntity.unit,
                                    dbId = itemEntity.dbId,
                                    code = itemEntity.code,
                                    imagePath = itemEntity.imagePath,
                                    unitPrice = itemEntity.unitPrice,
                                    quantity = itemEntity.quantity,
                                    totalAmount = itemEntity.totalAmount,
                                    orderIndex = itemEntity.orderIndex
                                )
                            }
                        ProjectModule(
                            moduleId = mod.moduleId,
                            code = mod.code,
                            title = mod.title,
                            orderIndex = mod.orderIndex,
                            items = moduleItems
                        )
                    }
                }
            )
        }
    }

    override suspend fun addModule(projectId: String, code: String, title: String) {
        val projectDb = getProjectDatabase(projectId)
        val entity = ProjectModuleEntity(
            moduleId = randomUUID(),
            projectId = projectId,
            code = code.trim(),
            title = title.trim()
        )
        projectDb.projectModuleDao().insertModule(entity)
    }

    override suspend fun deleteModule(projectId: String, moduleId: String) {
        val projectDb = getProjectDatabase(projectId)
        projectDb.projectItemDao().deleteItemsForModule(moduleId)
        projectDb.projectModuleDao().deleteModule(moduleId)
    }

    override suspend fun addItem(
        projectId: String,
        moduleId: String,
        code: String?,
        name: String,
        unit: String,
        quantity: Double,
        unitPrice: Double,
        dbId: String?,
        imagePath: String?
    ) {
        val projectDb = getProjectDatabase(projectId)
        val modules = projectDb.projectModuleDao().getModulesForProject(projectId).first()
        val validModuleId = if (modules.any { it.moduleId == moduleId }) {
            moduleId
        } else {
            modules.firstOrNull()?.moduleId ?: moduleId
        }
        val maxOrderIndex = projectDb.projectItemDao().getMaxOrderIndexForModule(validModuleId)
        val entity = ProjectItemEntity(
            itemId = randomUUID(),
            moduleId = validModuleId,
            name = name.trim(),
            unit = unit.trim(),
            dbId = dbId,
            code = code?.trim(),
            imagePath = imagePath,
            unitPrice = unitPrice,
            quantity = quantity,
            totalAmount = quantity * unitPrice,
            orderIndex = maxOrderIndex + 1
        )
        projectDb.projectItemDao().insertItem(entity)
    }

    override fun getProjectItemById(projectId: String, itemId: String): Flow<ProjectItem?> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(
                projectDb.projectItemDao().getItemById(itemId).map { itemEntity ->
                    itemEntity?.let {
                        ProjectItem(
                            itemId = it.itemId,
                            moduleId = it.moduleId,
                            name = it.name,
                            unit = it.unit,
                            dbId = it.dbId,
                            code = it.code,
                            imagePath = it.imagePath,
                            unitPrice = it.unitPrice,
                            quantity = it.quantity,
                            totalAmount = it.totalAmount,
                            orderIndex = it.orderIndex
                        )
                    }
                }
            )
        }
    }

    override suspend fun updateItemDetails(
        projectId: String,
        itemId: String,
        name: String,
        code: String?,
        unit: String
    ) {
        val projectDb = getProjectDatabase(projectId)
        val normalizedName = name.trim()
        val normalizedCode = code?.trim()?.ifBlank { null }
        val normalizedUnit = unit.trim().ifBlank { "unid" }
        projectDb.projectItemDao().updateItemDetails(itemId, normalizedName, normalizedCode, normalizedUnit)
    }

    override suspend fun updateItemQuantityAndPrice(projectId: String, itemId: String, quantity: Double, unitPrice: Double) {
        val projectDb = getProjectDatabase(projectId)
        projectDb.projectItemDao().updateItemQuantityAndPrice(itemId, quantity, unitPrice)
    }

    override suspend fun deleteItem(projectId: String, itemId: String) {
        val projectDb = getProjectDatabase(projectId)
        val allItems = projectDb.projectItemDao().getAllItems().first()
        val itemToDelete = allItems.find { it.itemId == itemId }
        val moduleId = itemToDelete?.moduleId
        projectDb.projectItemDao().deleteItem(itemId)
        if (moduleId != null) {
            val remainingItems = projectDb.projectItemDao().getItemsForModule(moduleId).first()
            val updatedItems = remainingItems.mapIndexed { index, item ->
                item.copy(orderIndex = index + 1)
            }
            if (updatedItems.isNotEmpty()) {
                projectDb.projectItemDao().insertItems(updatedItems)
            }
        }
    }

    override suspend fun reorderProjectItems(projectId: String, moduleId: String, reorderedItemIds: List<String>) {
        val projectDb = getProjectDatabase(projectId)
        val allItemsMap = projectDb.projectItemDao().getAllItems().first().associateBy { it.itemId }
        val updatedItems = reorderedItemIds.mapIndexedNotNull { index, itemId ->
            val entity = allItemsMap[itemId]
            entity?.copy(orderIndex = index + 1)
        }
        if (updatedItems.isNotEmpty()) {
            projectDb.projectItemDao().insertItems(updatedItems)
        }
    }

    override fun getProjectTotalAmount(projectId: String): Flow<Double> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(projectDb.projectItemDao().getTotalAmountForProject(projectId))
        }
    }

    override suspend fun importDbItemToModule(
        projectId: String,
        moduleId: String,
        dbSubItem: DbSubItem
    ) {
        val projectDb = getProjectDatabase(projectId)
        val modules = projectDb.projectModuleDao().getModulesForProject(projectId).first()
        val validModuleId = if (modules.any { it.moduleId == moduleId }) {
            moduleId
        } else {
            modules.firstOrNull()?.moduleId ?: moduleId
        }
        val maxOrderIndex = projectDb.projectItemDao().getMaxOrderIndexForModule(validModuleId)
        val newItemId = randomUUID()
        val entity = ProjectItemEntity(
            itemId = newItemId,
            moduleId = validModuleId,
            name = dbSubItem.name.trim(),
            unit = dbSubItem.unit.trim(),
            dbId = dbSubItem.dbId,
            code = dbSubItem.code?.trim(),
            imagePath = dbSubItem.imagePath,
            unitPrice = dbSubItem.total ?: 0.0,
            quantity = 1.0,
            totalAmount = dbSubItem.total ?: 0.0,
            orderIndex = maxOrderIndex + 1
        )
        projectDb.projectItemDao().insertItem(entity)

        runCatching {
            val resources = dbItemResourceDao.getResourcesForDbItem(dbSubItem.itemId).first()
            if (resources.isNotEmpty()) {
                val masterResourcesMap = resourceDao.getResources().first().associateBy { it.resourceId }

                val orderCounters = mutableMapOf<ResourceFilterType, Int>()
                val projectItemResources = resources.map { res ->
                    val master = masterResourcesMap[res.resourceId]
                    val sectionId = master?.sectionId ?: res.sectionId
                    val resourceType = ResourceFilterType.fromSectionId(sectionId)
                    val nextOrderIndex = (orderCounters[resourceType] ?: 0) + 1
                    orderCounters[resourceType] = nextOrderIndex

                    ProjectItemResourceEntity(
                        itemId = newItemId,
                        resourceId = res.resourceId,
                        quantity = res.quantity,
                        orderIndex = nextOrderIndex
                    )
                }
                projectDb.projectItemResourceDao().insertProjectItemResources(projectItemResources)

                val projectResourceEntities = resources.map { res ->
                    val master = masterResourcesMap[res.resourceId]
                    ProjectResourceEntity(
                        resourceId = res.resourceId,
                        name = master?.name ?: res.name,
                        unit = master?.unit ?: res.unit,
                        makerId = master?.makerId ?: "",
                        sectionId = master?.sectionId ?: res.sectionId ?: "",
                        specId = master?.specId,
                        providerId = master?.providerId,
                        price = master?.price ?: res.price ?: 0.0,
                        quoteDate = master?.quoteDate
                    )
                }
                projectDb.projectResourceDao().insertProjectResources(projectResourceEntities)
            }
        }
    }

    override fun getProjectIncidenceFormats(projectId: String): Flow<List<IncidenceFormat>> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(
                projectDb.projectIncidenceFormatDao().getIncidenceFormatsForProject(projectId).map { list ->
                    list.map { entity ->
                        IncidenceFormat(
                            incidenceId = entity.incidenceId,
                            codigo = entity.codigo,
                            name = entity.name,
                            percent = entity.percent,
                            formula = entity.formula,
                            decimalId = entity.decimalId,
                            isVisible = entity.isVisible
                        )
                    }
                }
            )
        }
    }

    override suspend fun saveProjectIncidenceFormats(projectId: String, formats: List<IncidenceFormat>) {
        val projectDb = getProjectDatabase(projectId)
        val entities = formats.map { format ->
            ProjectIncidenceFormatEntity(
                incidenceId = format.incidenceId,
                projectId = projectId,
                codigo = format.codigo,
                name = format.name,
                percent = format.percent,
                formula = format.formula,
                decimalId = format.decimalId,
                isVisible = format.isVisible
            )
        }
        projectDb.projectIncidenceFormatDao().insertIncidenceFormats(entities)
    }

    override fun getApuResourcesForProjectItem(projectId: String, itemId: String): Flow<List<ApuResourceItem>> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(
                projectDb.projectItemResourceDao().getResourcesForProjectItem(itemId).map { list ->
                    list.map { res ->
                        ApuResourceItem(
                            code = res.resourceId,
                            description = res.name,
                            unit = res.unit,
                            quantity = res.quantity,
                            unitPrice = res.price ?: 0.0,
                            sectionId = res.sectionId,
                            orderIndex = res.orderIndex
                        )
                    }
                }
            )
        }
    }

    override fun getProjectResourcesSummary(projectId: String): Flow<List<ResourceSummaryItem>> {
        return flow {
            val projectDb = getProjectDatabase(projectId)
            emitAll(
                projectDb.projectItemResourceDao().getProjectResourcesSummary().map { rows ->
                    rows.map { row ->
                        ResourceSummaryItem(
                            resourceId = row.resourceId,
                            name = row.name,
                            unit = row.unit,
                            unitPrice = row.unitPrice,
                            type = ResourceFilterType.fromSectionId(row.sectionId),
                            totalQuantity = row.totalQuantity,
                        )
                    }
                }
            )
        }
    }

    override suspend fun updateProjectResourceUnitPrice(
        projectId: String,
        resourceId: String,
        unitPrice: Double
    ) {
        val projectDb = getProjectDatabase(projectId)
        val projectResourceDao = projectDb.projectResourceDao()
        val existingResource = projectResourceDao.getProjectResourceById(resourceId)
        if (existingResource != null) {
            projectResourceDao.updateProjectResourcePrice(resourceId, unitPrice)
        } else {
            val master = runCatching {
                resourceDao.getResources().first().find { it.resourceId == resourceId }
            }.getOrNull()
            projectResourceDao.insertProjectResource(
                ProjectResourceEntity(
                    resourceId = resourceId,
                    name = master?.name ?: resourceId,
                    unit = master?.unit ?: "unid",
                    makerId = master?.makerId ?: "",
                    sectionId = master?.sectionId ?: "",
                    specId = master?.specId,
                    providerId = master?.providerId,
                    price = unitPrice,
                    quoteDate = master?.quoteDate
                )
            )
        }

        val affectedItemIds = projectDb.projectItemResourceDao().getItemIdsUsingResource(resourceId)
        if (affectedItemIds.isEmpty()) return

        val incidences = getProjectIncidenceFormats(projectId).first()
        affectedItemIds.forEach { itemId ->
            val itemResources = projectDb.projectItemResourceDao()
                .getResourcesForProjectItem(itemId)
                .first()
                .map { res ->
                    ApuResourceItem(
                        code = res.resourceId,
                        description = res.name,
                        unit = res.unit,
                        quantity = res.quantity,
                        unitPrice = res.price ?: 0.0,
                        sectionId = res.sectionId,
                        orderIndex = res.orderIndex
                    )
                }
            val calculation = ApuCalculator.calculate(
                resources = itemResources,
                incidenceFormats = incidences,
                sortByOrderIndex = true,
                fallbackTotal = null,
            )
            projectDb.projectItemDao().updateItemUnitPrice(itemId, calculation.grandTotal)
        }
    }

    override suspend fun addResourceToProjectItem(
        projectId: String,
        itemId: String,
        resourceId: String,
        quantity: Double
    ) {
        val projectDb = getProjectDatabase(projectId)
        val existingRelation = projectDb.projectItemResourceDao().getProjectItemResource(itemId, resourceId)
        if (existingRelation != null) {
            projectDb.projectItemResourceDao().updateQuantity(itemId, resourceId, quantity)
            return
        }

        var projectResource = projectDb.projectResourceDao().getProjectResourceById(resourceId)
        if (projectResource == null) {
            runCatching {
                val master = resourceDao.getResources().first().find { it.resourceId == resourceId }
                if (master != null) {
                    val created = ProjectResourceEntity(
                        resourceId = master.resourceId,
                        name = master.name,
                        unit = master.unit,
                        makerId = master.makerId,
                        sectionId = master.sectionId,
                        specId = master.specId,
                        providerId = master.providerId,
                        price = master.price ?: 0.0,
                        quoteDate = master.quoteDate
                    )
                    projectDb.projectResourceDao().insertProjectResource(created)
                    projectResource = created
                }
            }
        }

        val targetType = ResourceFilterType.fromSectionId(projectResource?.sectionId)
        val currentResources = projectDb.projectItemResourceDao().getResourcesForProjectItem(itemId).first()
        val maxOrderForType = currentResources
            .filter { ResourceFilterType.fromSectionId(it.sectionId) == targetType }
            .maxOfOrNull { it.orderIndex } ?: 0

        val entity = ProjectItemResourceEntity(
            itemId = itemId,
            resourceId = resourceId,
            quantity = quantity,
            orderIndex = maxOrderForType + 1
        )
        projectDb.projectItemResourceDao().insertProjectItemResource(entity)
    }

    override suspend fun deleteResourceFromProjectItem(
        projectId: String,
        itemId: String,
        resourceId: String
    ) {
        val projectDb = getProjectDatabase(projectId)
        val deletedSectionId = projectDb.projectResourceDao().getProjectResourceById(resourceId)?.sectionId
        val deletedType = ResourceFilterType.fromSectionId(deletedSectionId)

        projectDb.projectItemResourceDao().deleteProjectItemResource(itemId, resourceId)

        val remainingSameType = projectDb.projectItemResourceDao()
            .getResourcesForProjectItem(itemId)
            .first()
            .filter { ResourceFilterType.fromSectionId(it.sectionId) == deletedType }

        remainingSameType.forEachIndexed { index, res ->
            val newOrder = index + 1
            if (res.orderIndex != newOrder) {
                projectDb.projectItemResourceDao().updateOrderIndex(itemId, res.resourceId, newOrder)
            }
        }
    }

    override suspend fun reorderProjectItemResources(
        projectId: String,
        itemId: String,
        reorderedResourceIds: List<String>
    ) {
        val projectDb = getProjectDatabase(projectId)
        reorderedResourceIds.forEachIndexed { index, resourceId ->
            projectDb.projectItemResourceDao().updateOrderIndex(
                itemId = itemId,
                resourceId = resourceId,
                orderIndex = index + 1
            )
        }
    }
}
