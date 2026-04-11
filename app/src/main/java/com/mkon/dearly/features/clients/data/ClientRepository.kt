package com.mkon.dearly.features.clients.data

import com.mkon.dearly.core.database.dao.ClientDao
import com.mkon.dearly.core.domain.mapper.toDomainModel
import com.mkon.dearly.core.domain.mapper.toDomainModelList
import com.mkon.dearly.core.domain.mapper.toEntity
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.features.clients.domain.ClientRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ClientRepositoryImpl @Inject constructor(
    private val clientDao: ClientDao
) : ClientRepository {

    override fun getAllClients(): Flow<List<Client>> {
        return clientDao.getAllClients().map { entities ->
            entities.toDomainModelList()
        }
    }

    override suspend fun getClientById(id: Int): Client? {
        return clientDao.getClientById(id)?.toDomainModel()
    }

    override suspend fun addClient(client: Client) {
        clientDao.insertClient(client.toEntity())
    }

    override suspend fun deleteClient(client: Client) {
        clientDao.deleteClient(client.toEntity())
    }
}