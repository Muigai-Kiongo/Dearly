package app.mkontech.dearly.features.invoicing.ui.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.core.billing.pdf.PdfInvoiceEngine
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.auth.GoogleDriveRepository
import javax.inject.Inject

@HiltViewModel
class InvoiceDetailViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val googleDriveRepository: GoogleDriveRepository,
    private val pdfEngine: PdfInvoiceEngine,
    private val brandingRepository: app.mkontech.dearly.core.billing.InvoiceBrandingRepository,
    private val application: Application,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceDetailState())
    val state = _state.asStateFlow()

    private val invoiceId: Int = checkNotNull(savedStateHandle["invoiceId"])

    init {
        loadInvoiceData()
    }

    /** Re-reads the invoice, e.g. after returning from the edit form. */
    fun reload() = loadInvoiceData(showSpinner = false)

    private fun loadInvoiceData(showSpinner: Boolean = true) {
        viewModelScope.launch {
            if (showSpinner) _state.update { it.copy(isLoading = true) }
            val invoice = invoiceRepository.getInvoiceById(invoiceId)
            if (invoice != null) {
                val client = clientRepository.getClientById(invoice.clientId)
                // Filter tasks by clientId and invoiceId from the cross-ref table
                // Tasks are linked through the task-client table, not tasks.invoiceId.
                val invoiceTasks = taskRepository.getTasksForInvoice(invoiceId).first()
                
                _state.update {
                    it.copy(
                        isLoading = false,
                        invoice = invoice,
                        client = client,
                        tasks = invoiceTasks,
                        lines = pdfEngine.linesFor(invoice, invoiceTasks),
                        number = brandingRepository.current().number(invoice.id)
                    )
                }
            } else {
                _state.update { it.copy(isLoading = false, error = "Invoice not found") }
            }
        }
    }

    fun onEvent(event: InvoiceDetailEvent) {
        when (event) {
            InvoiceDetailEvent.OnShareClick -> generateAndSharePdf()
            InvoiceDetailEvent.ResetPdf -> _state.update { it.copy(generatedPdf = null) }
            is InvoiceDetailEvent.OnSetStatus -> viewModelScope.launch {
                invoiceRepository.updateInvoiceStatus(invoiceId, event.status)
                _state.update { it.copy(invoice = it.invoice?.copy(status = event.status)) }
            }
            InvoiceDetailEvent.OnDelete -> viewModelScope.launch {
                _state.value.invoice?.let { invoiceRepository.deleteInvoice(it) }
                _state.update { it.copy(isDeleted = true) }
            }
            else -> {}
        }
    }

    private fun generateAndSharePdf() {
        val currentState = _state.value
        val invoice = currentState.invoice
        val client = currentState.client
        val tasks = currentState.tasks

        if (invoice != null && client != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val file = pdfEngine.generateInvoicePdf(invoice, client, tasks)
                if (file != null) {
                    _state.update { it.copy(generatedPdf = file) }
                    
                    // Trigger Google Drive Upload
                    val folderId = googleDriveRepository.getOrCreateAppFolder()
                    if (folderId != null) {
                        val cloudLink = googleDriveRepository.uploadInvoice(file, folderId)
                        if (cloudLink != null) {
                            invoiceRepository.updateDriveLink(invoice.id, cloudLink)
                            // Optionally update state to show the link
                        }
                    }
                } else {
                    _state.update { it.copy(error = "Failed to generate PDF") }
                }
            }
        }
    }
}
