package com.cobalto.core.database.project

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ProjectResource",
    indices = [
        Index(value = ["makerId"]),
        Index(value = ["sectionId"])
    ]
)
data class ProjectResourceEntity(
    @PrimaryKey
    @ColumnInfo(name = "resourceId")
    val resourceId: String,
    val name: String,
    val unit: String,
    val makerId: String = "",
    val sectionId: String = "",
    val specId: String? = null,
    val providerId: String? = null,
    val price: Double? = 0.0,
    val quoteDate: String? = null
)
