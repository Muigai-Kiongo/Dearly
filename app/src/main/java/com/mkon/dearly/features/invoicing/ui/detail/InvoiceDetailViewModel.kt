package com.mkon.dearly.features.invoicing.ui.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.billing.pdf.PdfInvoiceEngine
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.invoicing.domain.InvoiceRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvoiceDetailViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    private val clientRepository: ClientRepository,
    private val taskRepository: TaskRepository,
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
                val allTasks = taskRepository.getAllTasks().first()
                val invoiceTasks = allTasks.filter { it.invoiceId == invoice.id }
                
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
            viewModelScope.launch {
                val file = pdfEngine.generateInvoicePdf(invoice, client, tasks)
                if (file != null) {
                    _state.update { it.copy(generatedPdf = file) }
                } else {
                    _state.update { it.copy(error = "Failed to generate PDF") }
                }
            }
        }
    }
}
