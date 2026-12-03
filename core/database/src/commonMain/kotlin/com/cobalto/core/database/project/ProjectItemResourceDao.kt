package com.cobalto.core.database.project

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class ProjectItemResourceWithDetails(
    val itemId: String,
    val resourceId: String,
    val name: String,
    val unit: String,
    val price: Double?,
    val quantity: Double,
    val sectionId: String? = null,
    val orderIndex: Int = 0
)

data class ProjectResourceSummaryRow(
    val resourceId: String,
    val name: String,
    val unit: String,
    val unitPrice: Double,
    val totalQuantity: Double,
    val sectionId: String? = null
)

@Dao
interface ProjectItemResourceDao {
    @Query("""
        SELECT pir.itemId, pir.resourceId, COALESCE(pr.name, pir.resourceId) AS name, COALESCE(pr.unit, 'unid') AS unit, pr.price, pir.quantity, pr.sectionId, pir.orderIndex
        FROM ProjectItemResource pir
        LEFT JOIN ProjectResource pr ON pir.resourceId = pr.resourceId
        WHERE pir.itemId = :itemId
        ORDER BY pir.orderIndex ASC, pir.resourceId ASC
    """)
    fun getResourcesForProjectItem(itemId: String): Flow<List<ProjectItemResourceWithDetails>>

    @Query("""
        SELECT
            pir.resourceId AS resourceId,
            COALESCE(pr.name, pir.resourceId) AS name,
            COALESCE(pr.unit, 'unid') AS unit,
            COALESCE(pr.price, 0.0) AS unitPrice,
            COALESCE(SUM(pir.quantity * pi.quantity), 0.0) AS totalQuantity,
            pr.sectionId AS sectionId
        FROM ProjectItemResource pir
        INNER JOIN ProjectItem pi ON pir.itemId = pi.itemId
        LEFT JOIN ProjectResource pr ON pir.resourceId = pr.resourceId
        GROUP BY pir.resourceId
        ORDER BY LOWER(COALESCE(pr.name, pir.resourceId)) ASC
    """)
    fun getProjectResourcesSummary(): Flow<List<ProjectResourceSummaryRow>>

    @Query("SELECT * FROM ProjectItemResource WHERE itemId = :itemId AND resourceId = :resourceId LIMIT 1")
    suspend fun getProjectItemResource(itemId: String, resourceId: String): ProjectItemResourceEntity?

    @Query("SELECT DISTINCT itemId FROM ProjectItemResource WHERE resourceId = :resourceId")
    suspend fun getItemIdsUsingResource(resourceId: String): List<String>

    @Upsert
    suspend fun insertProjectItemResources(itemResources: List<ProjectItemResourceEntity>)

    @Upsert
    suspend fun insertProjectItemResource(itemResource: ProjectItemResourceEntity)

    @Query("UPDATE ProjectItemResource SET quantity = :quantity WHERE itemId = :itemId AND resourceId = :resourceId")
    suspend fun updateQuantity(itemId: String, resourceId: String, quantity: Double)

    @Query("UPDATE ProjectItemResource SET orderIndex = :orderIndex WHERE itemId = :itemId AND resourceId = :resourceId")
    suspend fun updateOrderIndex(itemId: String, resourceId: String, orderIndex: Int)

    @Query("DELETE FROM ProjectItemResource WHERE itemId = :itemId AND resourceId = :resourceId")
    suspend fun deleteProjectItemResource(itemId: String, resourceId: String)

    @Query("DELETE FROM ProjectItemResource WHERE itemId = :itemId")
    suspend fun clearForProjectItem(itemId: String)

    @Query("DELETE FROM ProjectItemResource")
    suspend fun clearAllProjectItemResources()
}
