package tech.mkon.dearly.features.clients.data

import tech.mkon.dearly.core.database.dao.ClientDao
import tech.mkon.dearly.core.domain.mapper.toDomainModel
import tech.mkon.dearly.core.domain.mapper.toDomainModelList
import tech.mkon.dearly.core.domain.mapper.toEntity
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.widget.WidgetUpdateHelper
import tech.mkon.dearly.features.clients.domain.ClientRepository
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
        clientDao.insertClient(client.toEntity())
        updateWidget()
    }

    override suspend fun deleteClient(client: Client) {
        clientDao.deleteClient(client.toEntity())
        updateWidget()
    }
}