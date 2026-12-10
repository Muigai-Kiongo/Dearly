package app.mkontech.dearly.features.clients.domain

import app.mkontech.dearly.core.domain.model.Client
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun getAllClients(): Flow<List<Client>>
    fun getClientFinancialSummaries(): Flow<List<Client>>
    suspend fun getClientById(id: Int): Client?
    suspend fun addClient(client: Client)
    /** Inserts a new client and returns its id. */
    suspend fun createClient(client: Client): Int
    suspend fun deleteClient(client: Client)
}