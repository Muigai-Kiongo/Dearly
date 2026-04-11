package com.mkon.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE // Auto-deletes tasks if the project is deleted
        )
    ],
    indices = [androidx.room.Index(value = ["projectId"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int? = null,
    val clientId: Int? = null,
    val title: String,
    val description: String? = null,
    val isCompleted: Boolean = false,
    val isSuspended: Boolean = false,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)