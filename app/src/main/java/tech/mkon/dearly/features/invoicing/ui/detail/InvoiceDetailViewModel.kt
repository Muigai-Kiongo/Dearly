package tech.mkon.dearly.features.invoicing.ui.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.billing.pdf.PdfInvoiceEngine
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.invoicing.domain.InvoiceRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tech.mkon.dearly.core.auth.GoogleDriveRepository
import javax.inject.Inject

@HiltViewModel
class InvoiceDetailViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
    private val googleDriveRepository: GoogleDriveRepository,
    private val application: Application,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceDetailState())
    val state = _state.asStateFlow()

    private val invoiceId: Int = checkNotNull(savedStateHandle["invoiceId"])
    private val pdfEngine = PdfInvoiceEngine(application)

    init {
        loadInvoiceData()
    }

    private fun loadInvoiceData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val invoice = invoiceRepository.getInvoiceById(invoiceId)
            if (invoice != null) {
                val client = clientRepository.getClientById(invoice.clientId)
                // Filter tasks by clientId and invoiceId from the cross-ref table
                val invoiceTasks = taskRepository.getTasksForClient(invoice.clientId).first()
                    .filter { task ->
                         task.invoiceId == invoiceId
                    }
                
                _state.update {
                    it.copy(
                        isLoading = false,
                        invoice = invoice,
                        client = client,
                        tasks = invoiceTasks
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
