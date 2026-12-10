package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "task_client_cross_ref",
    primaryKeys = ["taskId", "clientId"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        androidx.room.Index(value = ["taskId"]),
        androidx.room.Index(value = ["clientId"])
    ]
)
data class TaskClientCrossRef(
    val taskId: Int,
    val clientId: Int,
    val invoiceId: Int? = null
)
