package com.mkon.dearly.features.clients.domain

import com.mkon.dearly.core.domain.model.Client
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun getAllClients(): Flow<List<Client>>
    suspend fun getClientById(id: Int): Client?
    suspend fun addClient(client: Client)
    suspend fun deleteClient(client: Client)
}