package app.mkontech.dearly.core.domain.mapper

import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.model.ClientFinancialSummary
import app.mkontech.dearly.core.domain.model.Client

fun ClientEntity.toDomainModel(pendingDues: Double? = null): Client {
    return Client(
        id = id,
        name = name,
        email = email,
        contactPhone = contactPhone,
        notes = notes,
        pendingDues = pendingDues
    )
}

fun ClientFinancialSummary.toDomainModel(): Client {
    return client.toDomainModel(pendingDues = pendingDues)
}

@JvmName("toDomainModelListFromSummary")
fun List<ClientFinancialSummary>.toDomainModelList(): List<Client> {
    return this.map { it.toDomainModel() }
}

fun Client.toEntity(): ClientEntity {
    return ClientEntity(
        id = id,
        name = name,
        email = email,
        contactPhone = contactPhone,
        notes = notes
    )
}

@JvmName("toDomainModelListFromEntity")
fun List<ClientEntity>.toDomainModelList(): List<Client> {
    return this.map { it.toDomainModel() }
}
