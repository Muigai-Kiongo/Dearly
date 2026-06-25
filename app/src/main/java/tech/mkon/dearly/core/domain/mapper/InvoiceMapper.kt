package tech.mkon.dearly.core.domain.mapper

import tech.mkon.dearly.core.database.entity.InvoiceEntity
import tech.mkon.dearly.core.database.entity.InvoiceStatus as EntityStatus
import tech.mkon.dearly.core.domain.model.Invoice
import tech.mkon.dearly.core.domain.model.InvoiceStatus as DomainStatus

fun InvoiceEntity.toDomainModel(): Invoice {
    return Invoice(
        id = id,
        clientId = clientId,
        amount = amount,
        status = status.toDomain(),
        issuedDate = issuedDate,
        dueDate = dueDate,
        googleDriveLink = googleDriveLink
    )
}

fun Invoice.toEntity(): InvoiceEntity {
    return InvoiceEntity(
        id = id,
        clientId = clientId,
        amount = amount,
        status = status.toEntity(),
        issuedDate = issuedDate,
        dueDate = dueDate,
        googleDriveLink = googleDriveLink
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
