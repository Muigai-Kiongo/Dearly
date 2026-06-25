package tech.mkon.dearly.features.invoicing.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import tech.mkon.dearly.core.domain.model.Invoice
import tech.mkon.dearly.core.domain.model.InvoiceStatus
import tech.mkon.dearly.core.navigation.AddEditInvoiceRoute
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.invoicing.domain.InvoiceRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddEditInvoiceViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val invoiceRepository: InvoiceRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val route = savedStateHandle.toRoute<AddEditInvoiceRoute>()
    
    private val _state = MutableStateFlow(AddEditInvoiceState(isLoading = true))
    val state = _state.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val clients = clientRepository.getAllClients().first()
            val initialClient = route.clientId?.let { id -> clients.find { it.id == id } }
            
            _state.update { it.copy(
                clients = clients,
                selectedClient = initialClient,
                isLoading = false
            ) }
            
            if (initialClient != null) {
                loadTasksForClient(initialClient.id)
            }
        }
    }

    private fun loadTasksForClient(clientId: Int) {
        viewModelScope.launch {
            taskRepository.getUnbilledCompletedTasksForClient(clientId).collect { tasks ->
                _state.update { it.copy(
                    availableTasks = tasks,
                    selectedTaskIds = tasks.map { t -> t.id }.toSet()
                ) }
                calculateTotal()
            }
        }
    }

    private fun calculateTotal() {
        val currentState = _state.value
        val selectedTasks = currentState.availableTasks.filter { it.id in currentState.selectedTaskIds }
        val total = selectedTasks.sumOf { task ->
            task.fixedPriceAmount ?: task.amount ?: 0.0
        }
        
        _state.update { it.copy(totalAmount = total) }
    }

    fun onEvent(event: AddEditInvoiceEvent) {
        when (event) {
            is AddEditInvoiceEvent.OnClientSelected -> {
                _state.update { it.copy(selectedClient = event.client) }
                loadTasksForClient(event.client.id)
            }
            is AddEditInvoiceEvent.OnTaskToggle -> {
                val currentSelected = _state.value.selectedTaskIds.toMutableSet()
                if (currentSelected.contains(event.taskId)) {
                    currentSelected.remove(event.taskId)
                } else {
                    currentSelected.add(event.taskId)
                }
                _state.update { it.copy(selectedTaskIds = currentSelected) }
                calculateTotal()
            }
            AddEditInvoiceEvent.OnGenerateInvoice -> {
                generateInvoice()
            }
            else -> {}
        }
    }

    private fun generateInvoice() {
        val currentState = _state.value
        val client = currentState.selectedClient ?: return
        if (currentState.selectedTaskIds.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            
            val invoiceId = invoiceRepository.createInvoice(
                Invoice(
                    id = 0,
                    clientId = client.id,
                    amount = currentState.totalAmount,
                    status = InvoiceStatus.DRAFT,
                    dueDate = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000)
                )
            ).toInt()
            
            taskRepository.markTasksAsInvoicedForClient(currentState.selectedTaskIds.toList(), client.id, invoiceId)
            
            _state.update { it.copy(isSaving = false, isSaved = true) }
        }
    }
}
