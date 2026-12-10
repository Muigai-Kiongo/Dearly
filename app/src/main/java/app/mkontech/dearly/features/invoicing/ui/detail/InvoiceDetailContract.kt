package app.mkontech.dearly.features.invoicing.ui.detail

import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.Task
import java.io.File

data class InvoiceDetailState(
    val isLoading: Boolean = false,
    val invoice: Invoice? = null,
    val client: Client? = null,
    val tasks: List<Task> = emptyList(),
    val generatedPdf: File? = null,
    val error: String? = null,
    val isDeleted: Boolean = false,
    val number: String? = null,
    val lines: List<app.mkontech.dearly.core.domain.model.InvoiceLine> = emptyList()
)

sealed interface InvoiceDetailEvent {
    data object OnShareClick : InvoiceDetailEvent
    data object OnBackClick : InvoiceDetailEvent
    data object ResetPdf : InvoiceDetailEvent
    data class OnSetStatus(val status: app.mkontech.dearly.core.domain.model.InvoiceStatus) : InvoiceDetailEvent
    data object OnDelete : InvoiceDetailEvent
    data object OnEdit : InvoiceDetailEvent
}
