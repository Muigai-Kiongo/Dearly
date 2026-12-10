package app.mkontech.dearly.core.database.model

import androidx.room.Embedded
import app.mkontech.dearly.core.database.entity.ClientEntity

data class ClientFinancialSummary(
    @Embedded val client: ClientEntity,
    val pendingDues: Double?
)
