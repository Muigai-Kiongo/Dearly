package com.mkon.dearly.features.invoicing.domain

import com.mkon.dearly.core.domain.model.Invoice
import com.mkon.dearly.core.domain.model.InvoiceStatus
import kotlinx.coroutines.flow.Flow

interface InvoiceRepository {
    fun getAllInvoices(): Flow<List<Invoice>>
    fun getInvoicesForClient(clientId: Int): Flow<List<Invoice>>
    suspend fun getInvoiceById(id: Int): Invoice?
    suspend fun createInvoice(invoice: Invoice): Long
    suspend fun updateInvoiceStatus(id: Int, status: InvoiceStatus)
    suspend fun deleteInvoice(invoice: Invoice)
}
