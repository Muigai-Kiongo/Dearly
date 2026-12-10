package app.mkontech.dearly.features.invoicing.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.mkontech.dearly.core.billing.InvoiceBrandingRepository
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.navigation.AddEditInvoiceRoute
import app.mkontech.dearly.core.ui.form.Validators
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddEditInvoiceViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val invoiceRepository: InvoiceRepository,
    private val brandingRepository: InvoiceBrandingRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val route = savedStateHandle.toRoute<AddEditInvoiceRoute>()
    private val _state = MutableStateFlow(AddEditInvoiceState(invoiceId = route.invoiceId, isLoading = true))
    val state = _state.asStateFlow()

    private var existing: Invoice? = null
    private var nextKey = 1L
    private fun key() = nextKey++

    init {
        viewModelScope.launch {
            val clients = clientRepository.getAllClients().first()
            val branding = brandingRepository.current()
            val invoice = route.invoiceId?.let { invoiceRepository.getInvoiceById(it) }
            existing = invoice
            if (invoice != null) {
                val client = clients.find { it.id == invoice.clientId }
                val onInvoice = taskRepository.getTasksForInvoice(invoice.id).first()
                val lines = if (invoice.items.isNotEmpty()) invoice.items.map { LineDraft.from(it, key()) }
                            else onInvoice.map { LineDraft.from(it, key()) }
                _state.update {
                    it.copy(
                        clients = clients,
                        selectedClient = client,
                        mode = if (lines.any { l -> l.taskId != null }) InvoiceMode.FROM_TASKS else InvoiceMode.MANUAL,
                        lines = lines,
                        dueDate = invoice.dueDate,
                        notes = invoice.notes.orEmpty(),
                        numberPreview = branding.number(invoice.id),
                        isLoading = false
                    )
                }
                client?.let { loadTasks(it.id, autoSelect = false, alsoOnInvoice = onInvoice) }
            } else {
                val initial = route.clientId?.let { id -> clients.find { it.id == id } }
                _state.update {
                    it.copy(
                        clients = clients,
                        selectedClient = initial,
                        // With no clients yet, start in manual mode with a new-client name field.
                        mode = if (clients.isEmpty()) InvoiceMode.MANUAL else InvoiceMode.FROM_TASKS,
                        isNewClient = clients.isEmpty(),
                        lines = if (clients.isEmpty()) listOf(LineDraft(key())) else emptyList(),
                        dueDate = System.currentTimeMillis() + branding.dueDays * 86_400_000L,
                        numberPreview = branding.numberPrefix + "…",
                        isLoading = false
                    )
                }
                initial?.let { loadTasks(it.id, autoSelect = true) }
            }
        }
    }

    private var tasksJob: Job? = null

    private fun loadTasks(clientId: Int, autoSelect: Boolean, alsoOnInvoice: List<Task> = emptyList()) {
        tasksJob?.cancel()
        tasksJob = viewModelScope.launch {
            var first = true
            taskRepository.getUnbilledCompletedTasksForClient(clientId).collect { unbilled ->
                val tasks = (alsoOnInvoice + unbilled).distinctBy { it.id }
                _state.update { s ->
                    val lines = if (first && autoSelect && s.mode == InvoiceMode.FROM_TASKS && s.lines.none { it.taskId != null })
                        s.lines + tasks.map { LineDraft.from(it, key()) } else s.lines
                    s.copy(availableTasks = tasks, lines = lines)
                }
                first = false
            }
        }
    }

    fun onEvent(event: AddEditInvoiceEvent) {
        when (event) {
            is AddEditInvoiceEvent.OnModeChange -> _state.update { s ->
                val lines = if (event.mode == InvoiceMode.MANUAL && s.lines.isEmpty()) listOf(LineDraft(key())) else s.lines
                s.copy(mode = event.mode, lines = lines, isNewClient = if (event.mode == InvoiceMode.FROM_TASKS) false else s.isNewClient)
            }
            is AddEditInvoiceEvent.OnClientSelected -> {
                if (_state.value.selectedClient?.id == event.client.id && !_state.value.isNewClient) return
                // Task lines belong to the previous client.
                _state.update { it.copy(selectedClient = event.client, isNewClient = false, lines = it.lines.filter { l -> l.taskId == null }) }
                loadTasks(event.client.id, autoSelect = !_state.value.isEditMode)
            }
            is AddEditInvoiceEvent.OnNewClientToggle -> {
                if (event.on) {
                    tasksJob?.cancel()
                    _state.update { it.copy(isNewClient = true, selectedClient = null, availableTasks = emptyList(),
                        mode = InvoiceMode.MANUAL, lines = it.lines.filter { l -> l.taskId == null }.ifEmpty { listOf(LineDraft(key())) }) }
                } else _state.update { it.copy(isNewClient = false) }
            }
            is AddEditInvoiceEvent.OnNewClientName -> _state.update { it.copy(newClientName = event.name) }
            is AddEditInvoiceEvent.OnNewClientPhone -> _state.update { it.copy(newClientPhone = event.phone) }
            is AddEditInvoiceEvent.OnTaskToggle -> _state.update { s ->
                if (event.taskId in s.selectedTaskIds) s.copy(lines = s.lines.filterNot { it.taskId == event.taskId })
                else s.availableTasks.find { it.id == event.taskId }?.let { s.copy(lines = s.lines + LineDraft.from(it, key())) } ?: s
            }
            is AddEditInvoiceEvent.OnSelectAll -> _state.update { s ->
                if (event.select) s.copy(lines = s.lines + s.availableTasks.filter { it.id !in s.selectedTaskIds }.map { LineDraft.from(it, key()) })
                else s.copy(lines = s.lines.filter { it.taskId == null })
            }
            AddEditInvoiceEvent.OnAddLine -> _state.update { it.copy(lines = it.lines + LineDraft(key())) }
            is AddEditInvoiceEvent.OnLineChange -> _state.update { s -> s.copy(lines = s.lines.map { if (it.key == event.line.key) event.line else it }) }
            is AddEditInvoiceEvent.OnRemoveLine -> _state.update { s -> s.copy(lines = s.lines.filterNot { it.key == event.key }) }
            is AddEditInvoiceEvent.OnDueDateChange -> _state.update { it.copy(dueDate = event.date) }
            is AddEditInvoiceEvent.OnNotesChange -> _state.update { it.copy(notes = event.notes) }
            AddEditInvoiceEvent.OnGenerateInvoice -> save()
            AddEditInvoiceEvent.OnBack -> Unit
        }
    }

    private fun save() {
        _state.update { it.copy(showErrors = true) }
        val s = _state.value
        if (s.error != null || s.isSaving) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val clientId = if (s.isNewClient) {
                clientRepository.createClient(
                    Client(id = 0, name = s.newClientName.trim(),
                        contactPhone = s.newClientPhone.takeIf { it.isNotBlank() }?.let { Validators.normalizePhone(it) })
                )
            } else s.selectedClient!!.id

            val items = s.lines.map { it.toLine() }
            val taskIds = s.selectedTaskIds.toList()
            val notes = s.notes.trim().ifEmpty { null }
            val old = existing
            val invoiceId = if (old != null) {
                invoiceRepository.updateInvoice(old.copy(clientId = clientId, amount = s.totalAmount, dueDate = s.dueDate, items = items, notes = notes))
                invoiceRepository.releaseTasks(old.id)
                old.id
            } else {
                invoiceRepository.createInvoice(
                    Invoice(clientId = clientId, amount = s.totalAmount, status = InvoiceStatus.DRAFT, dueDate = s.dueDate, items = items, notes = notes)
                ).toInt()
            }
            if (taskIds.isNotEmpty()) taskRepository.markTasksAsInvoicedForClient(taskIds, clientId, invoiceId)
            _state.update { it.copy(isSaving = false, isSaved = true) }
        }
    }
}
