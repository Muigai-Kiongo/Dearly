package tech.mkon.dearly.features.clients.domain

import tech.mkon.dearly.core.domain.model.Client
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun getAllClients(): Flow<List<Client>>
    fun getClientFinancialSummaries(): Flow<List<Client>>
    suspend fun getClientById(id: Int): Client?
    suspend fun addClient(client: Client)
    suspend fun deleteClient(client: Client)
}