package app.mkontech.dearly.features.invoicing.ui

import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import java.io.File

enum class InvoiceFilter(val label: String) { ALL("All"), UNPAID("Unpaid"), PAID("Paid"), OVERDUE("Overdue") }

data class InvoiceListState(
    val invoices: List<Invoice> = emptyList(),
    val clientNames: Map<Int, String> = emptyMap(),
    val filter: InvoiceFilter = InvoiceFilter.ALL,
    val numberPrefix: String = "INV-",
    val totalBilled: Double = 0.0,
    val totalUnpaid: Double = 0.0,
    val totalPaid: Double = 0.0,
    val isLoading: Boolean = false,
    val pdfToShare: File? = null
)

/** Overdue if marked so, or unpaid and past its due date. */
fun Invoice.effectiveStatus(now: Long = System.currentTimeMillis()): InvoiceStatus =
    if (status != InvoiceStatus.PAID && dueDate != null && dueDate < now) InvoiceStatus.OVERDUE else status

sealed interface InvoiceListEvent {
    data class OnDeleteInvoice(val invoice: Invoice) : InvoiceListEvent
    data object OnCreateInvoiceClicked : InvoiceListEvent
    data class OnShareInvoiceClicked(val invoice: Invoice) : InvoiceListEvent
    data class OnInvoiceClicked(val invoiceId: Int) : InvoiceListEvent
    data class OnSetStatus(val invoice: Invoice, val status: InvoiceStatus) : InvoiceListEvent
    data class OnFilterChange(val filter: InvoiceFilter) : InvoiceListEvent
    data object OnPdfShared : InvoiceListEvent
}
