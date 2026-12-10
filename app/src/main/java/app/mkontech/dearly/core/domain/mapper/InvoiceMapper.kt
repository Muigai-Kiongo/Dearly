package app.mkontech.dearly.core.domain.mapper

import app.mkontech.dearly.core.database.entity.InvoiceEntity
import app.mkontech.dearly.core.database.entity.InvoiceStatus as EntityStatus
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus as DomainStatus

fun InvoiceEntity.toDomainModel(): Invoice {
    return Invoice(
        id = id,
        clientId = clientId,
        amount = amount,
        status = status.toDomain(),
        issuedDate = issuedDate,
        dueDate = dueDate,
        googleDriveLink = googleDriveLink,
        items = lineItems?.let { runCatching { lineJson.decodeFromString(kotlinx.serialization.builtins.ListSerializer(app.mkontech.dearly.core.domain.model.InvoiceLine.serializer()), it) }.getOrNull() } ?: emptyList(),
        notes = notes
    )
}

private val lineJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

fun Invoice.toEntity(): InvoiceEntity {
    return InvoiceEntity(
        id = id,
        clientId = clientId,
        amount = amount,
        status = status.toEntity(),
        issuedDate = issuedDate,
        dueDate = dueDate,
        googleDriveLink = googleDriveLink,
        lineItems = if (items.isEmpty()) null else lineJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(app.mkontech.dearly.core.domain.model.InvoiceLine.serializer()), items),
        notes = notes
    )
}

private fun EntityStatus.toDomain(): DomainStatus = when (this) {
    EntityStatus.DRAFT -> DomainStatus.DRAFT
    EntityStatus.SENT -> DomainStatus.SENT
    EntityStatus.PAID -> DomainStatus.PAID
    EntityStatus.OVERDUE -> DomainStatus.OVERDUE
}

private fun DomainStatus.toEntity(): EntityStatus = when (this) {
    DomainStatus.DRAFT -> EntityStatus.DRAFT
    DomainStatus.SENT -> EntityStatus.SENT
    DomainStatus.PAID -> EntityStatus.PAID
    DomainStatus.OVERDUE -> EntityStatus.OVERDUE
}

fun List<InvoiceEntity>.toDomainModelList(): List<Invoice> {
    return this.map { it.toDomainModel() }
}
