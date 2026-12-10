package app.mkontech.dearly.features.invoicing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.core.billing.pdf.PdfInvoiceEngine
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvoiceListViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val pdfInvoiceEngine: PdfInvoiceEngine,
    brandingRepository: app.mkontech.dearly.core.billing.InvoiceBrandingRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceListState(isLoading = true))
    val state: StateFlow<InvoiceListState> = combine(
        invoiceRepository.getAllInvoices(),
        clientRepository.getAllClients(),
        brandingRepository.branding,
        _state
    ) { invoices, clients, branding, currentState ->
        val now = System.currentTimeMillis()
        val unpaid = invoices.filter { it.status != InvoiceStatus.PAID }
        currentState.copy(
            invoices = invoices.filter {
                when (currentState.filter) {
                    InvoiceFilter.ALL -> true
                    InvoiceFilter.UNPAID -> it.status != InvoiceStatus.PAID
                    InvoiceFilter.PAID -> it.status == InvoiceStatus.PAID
                    InvoiceFilter.OVERDUE -> it.effectiveStatus(now) == InvoiceStatus.OVERDUE
                }
            }.sortedByDescending { it.issuedDate },
            clientNames = clients.associate { it.id to it.name },
            numberPrefix = branding.numberPrefix,
            totalBilled = invoices.sumOf { it.amount },
            totalUnpaid = unpaid.sumOf { it.amount },
            totalPaid = invoices.filter { it.status == InvoiceStatus.PAID }.sumOf { it.amount },
            isLoading = false
        )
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
            is InvoiceListEvent.OnSetStatus -> {
                viewModelScope.launch { invoiceRepository.updateInvoiceStatus(event.invoice.id, event.status) }
            }
            is InvoiceListEvent.OnFilterChange -> _state.update { it.copy(filter = event.filter) }
            InvoiceListEvent.OnPdfShared -> {
                _state.update { it.copy(pdfToShare = null) }
            }
            else -> {}
        }
    }
}
