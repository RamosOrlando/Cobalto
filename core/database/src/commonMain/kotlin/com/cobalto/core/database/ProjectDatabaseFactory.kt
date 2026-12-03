package com.cobalto.core.database

import androidx.room.RoomDatabase

expect class ProjectDatabaseFactory {
    fun createDatabaseBuilder(fileName: String): RoomDatabase.Builder<ProjectDatabase>
    fun deleteDatabaseFile(fileName: String): Boolean
}
