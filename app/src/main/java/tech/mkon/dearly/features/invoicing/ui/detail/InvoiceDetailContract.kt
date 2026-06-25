package tech.mkon.dearly.features.invoicing.ui.detail

import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Invoice
import tech.mkon.dearly.core.domain.model.Task
import java.io.File

data class InvoiceDetailState(
    val isLoading: Boolean = false,
    val invoice: Invoice? = null,
    val client: Client? = null,
    val tasks: List<Task> = emptyList(),
    val generatedPdf: File? = null,
    val error: String? = null
)

sealed interface InvoiceDetailEvent {
    data object OnShareClick : InvoiceDetailEvent
    data object OnBackClick : InvoiceDetailEvent
    data object ResetPdf : InvoiceDetailEvent
}
