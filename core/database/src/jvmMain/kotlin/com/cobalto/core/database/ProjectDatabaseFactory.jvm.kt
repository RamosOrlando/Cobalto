package com.cobalto.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

actual class ProjectDatabaseFactory {
    actual fun createDatabaseBuilder(fileName: String): RoomDatabase.Builder<ProjectDatabase> {
        val userHome = System.getProperty("user.home") ?: "."
        val baseDir = File(userHome, "CobaltoProjects")
        baseDir.mkdirs()
        val file = if (fileName.startsWith("/")) File(fileName) else File(baseDir, fileName)
        file.parentFile?.mkdirs()
        return Room.databaseBuilder<ProjectDatabase>(
            name = file.absolutePath,
            factory = { ProjectDatabaseConstructor.initialize() }
        )
    }

    actual fun deleteDatabaseFile(fileName: String): Boolean {
        val userHome = System.getProperty("user.home") ?: "."
        val baseDir = File(userHome, "CobaltoProjects")
        val file = if (fileName.startsWith("/")) File(fileName) else File(baseDir, fileName)
        val deleted = file.delete()
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        return deleted
    }
}
