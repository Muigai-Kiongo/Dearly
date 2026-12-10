package app.mkontech.dearly.features.invoicing.domain

import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import kotlinx.coroutines.flow.Flow

interface InvoiceRepository {
    fun getAllInvoices(): Flow<List<Invoice>>
    fun getInvoicesForClient(clientId: Int): Flow<List<Invoice>>
    suspend fun getInvoiceById(id: Int): Invoice?
    suspend fun createInvoice(invoice: Invoice): Long
    suspend fun updateInvoiceStatus(id: Int, status: InvoiceStatus)
    suspend fun updateDriveLink(id: Int, link: String)
    suspend fun deleteInvoice(invoice: Invoice)
    /** Saves edits to an existing invoice (UPDATE, never REPLACE). */
    suspend fun updateInvoice(invoice: Invoice)
    /** Un-bills every task attached to this invoice. */
    suspend fun releaseTasks(invoiceId: Int)
}
