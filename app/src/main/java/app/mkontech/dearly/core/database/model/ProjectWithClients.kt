package app.mkontech.dearly.core.database.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.entity.ProjectClientCrossRef
import app.mkontech.dearly.core.database.entity.ProjectEntity

data class ProjectWithClients(
    @Embedded val project: ProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ProjectClientCrossRef::class,
            parentColumn = "projectId",
            entityColumn = "clientId"
        )
    )
    val clients: List<ClientEntity>
)
