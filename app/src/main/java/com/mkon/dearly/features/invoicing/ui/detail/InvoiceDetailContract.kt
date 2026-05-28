package com.mkon.dearly.features.invoicing.ui.detail

import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Invoice
import com.mkon.dearly.core.domain.model.Task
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
