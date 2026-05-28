package com.mkon.dearly.features.invoicing.data

import com.mkon.dearly.core.database.dao.InvoiceDao
import com.mkon.dearly.core.domain.mapper.toDomainModel
import com.mkon.dearly.core.domain.mapper.toDomainModelList
import com.mkon.dearly.core.domain.mapper.toEntity
import com.mkon.dearly.core.domain.model.Invoice
import com.mkon.dearly.core.domain.model.InvoiceStatus
import com.mkon.dearly.features.invoicing.domain.InvoiceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import com.mkon.dearly.core.database.entity.InvoiceStatus as EntityStatus

class InvoiceRepositoryImpl @Inject constructor(
    private val invoiceDao: InvoiceDao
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

    override suspend fun deleteInvoice(invoice: Invoice) {
        invoiceDao.deleteInvoice(invoice.toEntity())
    }
}
