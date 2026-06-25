package tech.mkon.dearly.core.database.model

import androidx.room.Embedded
import tech.mkon.dearly.core.database.entity.ClientEntity

data class ClientFinancialSummary(
    @Embedded val client: ClientEntity,
    val pendingDues: Double?
)
