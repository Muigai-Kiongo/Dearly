package tech.mkon.dearly.features.invoicing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.billing.pdf.PdfInvoiceEngine
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.invoicing.domain.InvoiceRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvoiceListViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val pdfInvoiceEngine: PdfInvoiceEngine
) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceListState(isLoading = true))
    val state: StateFlow<InvoiceListState> = combine(
        invoiceRepository.getAllInvoices(),
        _state
    ) { invoices, currentState ->
        currentState.copy(invoices = invoices, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InvoiceListState(isLoading = true)
    )

    fun onEvent(event: InvoiceListEvent) {
        when (event) {
            is InvoiceListEvent.OnDeleteInvoice -> {
                viewModelScope.launch {
                    invoiceRepository.deleteInvoice(event.invoice)
                }
            }
            is InvoiceListEvent.OnShareInvoiceClicked -> {
                viewModelScope.launch {
                    val client = clientRepository.getClientById(event.invoice.clientId) ?: return@launch
                    // Note: We need a way to get tasks for a specific invoice. 
                    // Assuming TaskRepository has or needs a method for this.
                    // For now, let's assume we can filter or have a dedicated method.
                    val tasks = taskRepository.getAllTasks().first().filter { it.invoiceId == event.invoice.id }
                    
                    val pdfFile = pdfInvoiceEngine.generateInvoicePdf(event.invoice, client, tasks)
                    _state.update { it.copy(pdfToShare = pdfFile) }
                }
            }
            InvoiceListEvent.OnPdfShared -> {
                _state.update { it.copy(pdfToShare = null) }
            }
            else -> {}
        }
    }
}
