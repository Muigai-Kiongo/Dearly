package tech.mkon.dearly.features.invoicing.ui

import tech.mkon.dearly.core.domain.model.Invoice
import java.io.File

data class InvoiceListState(
    val invoices: List<Invoice> = emptyList(),
    val isLoading: Boolean = false,
    val pdfToShare: File? = null
)

sealed interface InvoiceListEvent {
    data class OnDeleteInvoice(val invoice: Invoice) : InvoiceListEvent
    data object OnCreateInvoiceClicked : InvoiceListEvent
    data class OnShareInvoiceClicked(val invoice: Invoice) : InvoiceListEvent
    data class OnInvoiceClicked(val invoiceId: Int) : InvoiceListEvent
    data object OnPdfShared : InvoiceListEvent
}
