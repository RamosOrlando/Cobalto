package com.cobalto.core.database.project

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectResourceDao {
    @Query("SELECT * FROM ProjectResource ORDER BY resourceId ASC")
    fun getAllProjectResources(): Flow<List<ProjectResourceEntity>>

    @Query("SELECT * FROM ProjectResource WHERE resourceId = :resourceId LIMIT 1")
    suspend fun getProjectResourceById(resourceId: String): ProjectResourceEntity?

    @Upsert
    suspend fun insertProjectResources(resources: List<ProjectResourceEntity>)

    @Upsert
    suspend fun insertProjectResource(resource: ProjectResourceEntity)

    @Query("UPDATE ProjectResource SET price = :price WHERE resourceId = :resourceId")
    suspend fun updateProjectResourcePrice(resourceId: String, price: Double)

    @Query("DELETE FROM ProjectResource WHERE resourceId = :resourceId")
    suspend fun deleteProjectResource(resourceId: String)

    @Query("DELETE FROM ProjectResource")
    suspend fun clearAllProjectResources()
}
