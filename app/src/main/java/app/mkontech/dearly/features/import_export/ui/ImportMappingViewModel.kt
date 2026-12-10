package app.mkontech.dearly.features.import_export.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.features.import_export.domain.CsvImportExportManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ImportMappingViewModel @Inject constructor(
    private val csvManager: CsvImportExportManager
) : ViewModel() {

    private val _state = MutableStateFlow(ImportMappingState())
    val state = _state.asStateFlow()

    val appFields = listOf("Title", "Description", "StartTime", "IsCompleted")

    fun onEvent(event: ImportMappingEvent) {
        when (event) {
            is ImportMappingEvent.FileSelected -> {
                val headers = csvManager.readCsvHeaders(event.uri) ?: emptyList()
                _state.update { it.copy(csvUri = event.uri, headers = headers) }
            }
            is ImportMappingEvent.ColumnMapped -> {
                _state.update {
                    val newMapping = it.mapping.toMutableMap()
                    newMapping[event.appField] = event.csvHeader
                    it.copy(mapping = newMapping)
                }
            }
            ImportMappingEvent.ExecuteImport -> {
                executeImport()
            }
            ImportMappingEvent.DismissError -> {
                _state.update { it.copy(error = null) }
            }
        }
    }

    private fun executeImport() {
        val uri = state.value.csvUri ?: return
        val mapping = state.value.mapping
        
        if (mapping["Title"] == null) {
            _state.update { it.copy(error = "Title mapping is required") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isImporting = true) }
            try {
                csvManager.importTasks(uri, mapping)
                _state.update { it.copy(isImporting = false, importSuccess = true) }
            } catch (e: Exception) {
                _state.update { it.copy(isImporting = false, error = e.message ?: "Import failed") }
            }
        }
    }
}