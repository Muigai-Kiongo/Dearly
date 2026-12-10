package app.mkontech.dearly.features.clients.data

import app.mkontech.dearly.core.database.dao.ClientDao
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.core.domain.mapper.toDomainModelList
import app.mkontech.dearly.core.domain.mapper.toEntity
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.widget.WidgetUpdateHelper
import app.mkontech.dearly.features.clients.domain.ClientRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

class ClientRepositoryImpl @Inject constructor(
    private val clientDao: ClientDao,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ClientRepository {

    private val scope = CoroutineScope(Dispatchers.IO)

    private fun updateWidget() {
        scope.launch {
            widgetUpdateHelper.updateWidgets()
        }
    }

    override fun getAllClients(): Flow<List<Client>> {
        return clientDao.getAllClients().map { entities ->
            entities.toDomainModelList()
        }
    }

    override fun getClientFinancialSummaries(): Flow<List<Client>> {
        return clientDao.getClientFinancialSummaries().map { summaries ->
            summaries.toDomainModelList()
        }
    }

    override suspend fun getClientById(id: Int): Client? {
        return clientDao.getClientById(id)?.toDomainModel()
    }

    override suspend fun addClient(client: Client) {
        // Editing goes through UPDATE; REPLACE would cascade-delete this client's
        // invoices, payment milestones, subscriptions and task/project links.
        if (client.id != 0) clientDao.updateClient(client.toEntity()) else clientDao.insertClient(client.toEntity())
        updateWidget()
    }

    override suspend fun createClient(client: Client): Int {
        val id = clientDao.insertClient(client.copy(id = 0).toEntity()).toInt()
        updateWidget()
        return id
    }

    override suspend fun deleteClient(client: Client) {
        clientDao.deleteClient(client.toEntity())
        updateWidget()
    }
}