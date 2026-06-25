package tech.mkon.dearly.features.invoicing.ui

import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Task

data class AddEditInvoiceState(
    val selectedClient: Client? = null,
    val clients: List<Client> = emptyList(),
    val availableTasks: List<Task> = emptyList(),
    val selectedTaskIds: Set<Int> = emptySet(),
    val totalAmount: Double = 0.0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)

sealed interface AddEditInvoiceEvent {
    data class OnClientSelected(val client: Client) : AddEditInvoiceEvent
    data class OnTaskToggle(val taskId: Int) : AddEditInvoiceEvent
    object OnGenerateInvoice : AddEditInvoiceEvent
    object OnBack : AddEditInvoiceEvent
}
