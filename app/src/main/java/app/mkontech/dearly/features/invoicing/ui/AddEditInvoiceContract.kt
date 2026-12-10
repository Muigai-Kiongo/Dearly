package app.mkontech.dearly.features.invoicing.ui

import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.InvoiceLine
import app.mkontech.dearly.core.domain.model.Task

/** From tasks: tick finished tasks and adjust them. Manual: type every line yourself. */
enum class InvoiceMode { FROM_TASKS, MANUAL }

/** An editable invoice line. Numbers stay as text while typing. */
data class LineDraft(
    val key: Long,
    val description: String = "",
    val quantity: String = "1",
    val unitPrice: String = "",
    val details: String? = null,
    val taskId: Int? = null
) {
    val qty: Double? get() = quantity.replace(",", ".").toDoubleOrNull()
    val price: Double? get() = unitPrice.replace(",", "").toDoubleOrNull()
    val total: Double get() = (qty ?: 0.0) * (price ?: 0.0)
    val descriptionError: String? get() = if (description.isBlank()) "Describe this line" else null
    val quantityError: String? get() = qty?.let { if (it <= 0) "Above 0" else null } ?: "Number"
    val priceError: String? get() = price?.let { if (it < 0) "Not negative" else null } ?: "Enter a price"
    val isValid: Boolean get() = descriptionError == null && quantityError == null && priceError == null

    fun toLine() = InvoiceLine(description.trim(), details, qty ?: 1.0, price ?: 0.0, taskId)

    companion object {
        fun from(line: InvoiceLine, key: Long) = LineDraft(
            key, line.description, trimNumber(line.quantity), trimNumber(line.unitPrice), line.details, line.taskId
        )
        fun from(task: Task, key: Long) = LineDraft(
            key, task.title, "1", trimNumber(task.fixedPriceAmount ?: task.amount ?: 0.0), task.description, task.id
        )
        private fun trimNumber(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
    }
}

data class AddEditInvoiceState(
    val invoiceId: Int? = null,
    val mode: InvoiceMode = InvoiceMode.FROM_TASKS,
    val clients: List<Client> = emptyList(),
    val selectedClient: Client? = null,
    /** Typing a new client's name instead of picking one. */
    val isNewClient: Boolean = false,
    val newClientName: String = "",
    val newClientPhone: String = "",
    val availableTasks: List<Task> = emptyList(),
    val lines: List<LineDraft> = emptyList(),
    val dueDate: Long? = null,
    val notes: String = "",
    val numberPreview: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val showErrors: Boolean = false
) {
    val isEditMode: Boolean get() = invoiceId != null
    val selectedTaskIds: Set<Int> get() = lines.mapNotNull { it.taskId }.toSet()
    val totalAmount: Double get() = lines.sumOf { it.total }
    val clientError: String? get() = when {
        isNewClient && newClientName.isBlank() -> "Enter the client's name"
        !isNewClient && selectedClient == null -> "Choose who you're billing"
        else -> null
    }
    val error: String? get() = when {
        !showErrors -> null
        clientError != null -> clientError
        lines.isEmpty() -> if (mode == InvoiceMode.FROM_TASKS) "Tick a task or add a line" else "Add at least one line"
        lines.any { !it.isValid } -> "Fix the highlighted lines"
        else -> null
    }
}

sealed interface AddEditInvoiceEvent {
    data class OnModeChange(val mode: InvoiceMode) : AddEditInvoiceEvent
    data class OnClientSelected(val client: Client) : AddEditInvoiceEvent
    data class OnNewClientToggle(val on: Boolean) : AddEditInvoiceEvent
    data class OnNewClientName(val name: String) : AddEditInvoiceEvent
    data class OnNewClientPhone(val phone: String) : AddEditInvoiceEvent
    data class OnTaskToggle(val taskId: Int) : AddEditInvoiceEvent
    data class OnSelectAll(val select: Boolean) : AddEditInvoiceEvent
    object OnAddLine : AddEditInvoiceEvent
    data class OnLineChange(val line: LineDraft) : AddEditInvoiceEvent
    data class OnRemoveLine(val key: Long) : AddEditInvoiceEvent
    data class OnDueDateChange(val date: Long?) : AddEditInvoiceEvent
    data class OnNotesChange(val notes: String) : AddEditInvoiceEvent
    object OnGenerateInvoice : AddEditInvoiceEvent
    object OnBack : AddEditInvoiceEvent
}
