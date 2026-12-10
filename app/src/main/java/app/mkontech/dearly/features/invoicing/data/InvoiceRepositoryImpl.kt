package app.mkontech.dearly.features.invoicing.data

import app.mkontech.dearly.core.database.dao.InvoiceDao
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.core.domain.mapper.toDomainModelList
import app.mkontech.dearly.core.domain.mapper.toEntity
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import app.mkontech.dearly.core.database.entity.InvoiceStatus as EntityStatus

class InvoiceRepositoryImpl @Inject constructor(
    private val invoiceDao: InvoiceDao,
    private val taskDao: app.mkontech.dearly.core.database.dao.TaskDao
) : InvoiceRepository {

    override fun getAllInvoices(): Flow<List<Invoice>> {
        return invoiceDao.getAllInvoices().map { it.toDomainModelList() }
    }

    override fun getInvoicesForClient(clientId: Int): Flow<List<Invoice>> {
        return invoiceDao.getInvoicesForClient(clientId).map { it.toDomainModelList() }
    }

    override suspend fun getInvoiceById(id: Int): Invoice? {
        return invoiceDao.getInvoiceById(id)?.toDomainModel()
    }

    override suspend fun createInvoice(invoice: Invoice): Long {
        return invoiceDao.insertInvoice(invoice.toEntity())
    }

    override suspend fun updateInvoiceStatus(id: Int, status: InvoiceStatus) {
        val entityStatus = when (status) {
            InvoiceStatus.DRAFT -> EntityStatus.DRAFT
            InvoiceStatus.SENT -> EntityStatus.SENT
            InvoiceStatus.PAID -> EntityStatus.PAID
            InvoiceStatus.OVERDUE -> EntityStatus.OVERDUE
        }
        invoiceDao.updateInvoiceStatus(id, entityStatus)
    }

    override suspend fun updateDriveLink(id: Int, link: String) {
        invoiceDao.updateDriveLink(id, link)
    }

    override suspend fun deleteInvoice(invoice: Invoice) {
        releaseTasks(invoice.id)
        invoiceDao.deleteInvoice(invoice.toEntity())
    }

    override suspend fun updateInvoice(invoice: Invoice) = invoiceDao.updateInvoice(invoice.toEntity())

    override suspend fun releaseTasks(invoiceId: Int) {
        taskDao.releaseInvoiceTasks(invoiceId)
        taskDao.releaseInvoiceTaskLinks(invoiceId)
    }
}
