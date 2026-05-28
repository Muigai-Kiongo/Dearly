package com.mkon.dearly.core.domain.mapper

import com.mkon.dearly.core.database.entity.ClientEntity
import com.mkon.dearly.core.domain.model.Client

fun ClientEntity.toDomainModel(): Client {
    return Client(
        id = id,
        name = name,
        email = email,
        contactPhone = contactPhone,
        notes = notes
    )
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

fun List<ClientEntity>.toDomainModelList(): List<Client> {
    return this.map { it.toDomainModel() }
}