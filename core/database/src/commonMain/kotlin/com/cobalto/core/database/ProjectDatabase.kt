package com.cobalto.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.cobalto.core.database.project.ProjectDao
import com.cobalto.core.database.project.ProjectEntity
import com.cobalto.core.database.project.ProjectIncidenceFormatDao
import com.cobalto.core.database.project.ProjectIncidenceFormatEntity
import com.cobalto.core.database.project.ProjectItemDao
import com.cobalto.core.database.project.ProjectItemEntity
import com.cobalto.core.database.project.ProjectItemResourceDao
import com.cobalto.core.database.project.ProjectItemResourceEntity
import com.cobalto.core.database.project.ProjectModuleDao
import com.cobalto.core.database.project.ProjectModuleEntity
import com.cobalto.core.database.project.ProjectResourceDao
import com.cobalto.core.database.project.ProjectResourceEntity

@Database(
    entities = [
        ProjectEntity::class,
        ProjectModuleEntity::class,
        ProjectItemEntity::class,
        ProjectItemResourceEntity::class,
        ProjectIncidenceFormatEntity::class,
        ProjectResourceEntity::class
    ],
    version = 2
)
@ConstructedBy(ProjectDatabaseConstructor::class)
abstract class ProjectDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun projectModuleDao(): ProjectModuleDao
    abstract fun projectItemDao(): ProjectItemDao
    abstract fun projectItemResourceDao(): ProjectItemResourceDao
    abstract fun projectIncidenceFormatDao(): ProjectIncidenceFormatDao
    abstract fun projectResourceDao(): ProjectResourceDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object ProjectDatabaseConstructor : RoomDatabaseConstructor<ProjectDatabase> {
    override fun initialize(): ProjectDatabase
}
