package app.mkontech.dearly.core.database.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.entity.EventClientCrossRef
import app.mkontech.dearly.core.database.entity.EventEntity

data class EventWithClients(
    @Embedded val event: EventEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = EventClientCrossRef::class,
            parentColumn = "eventId",
            entityColumn = "clientId"
        )
    )
    val clients: List<ClientEntity>
)
