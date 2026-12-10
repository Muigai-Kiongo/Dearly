package app.mkontech.dearly.core.database.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.entity.TaskClientCrossRef
import app.mkontech.dearly.core.database.entity.TaskEntity

data class TaskWithClients(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskClientCrossRef::class,
            parentColumn = "taskId",
            entityColumn = "clientId"
        )
    )
    val clients: List<ClientEntity>
)
