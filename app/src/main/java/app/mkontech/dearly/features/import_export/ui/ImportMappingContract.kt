package app.mkontech.dearly.features.import_export.ui

import android.net.Uri

data class ImportMappingState(
    val csvUri: Uri? = null,
    val headers: List<String> = emptyList(),
    val mapping: Map<String, String> = emptyMap(),
    val isImporting: Boolean = false,
    val error: String? = null,
    val importSuccess: Boolean = false
)

sealed class ImportMappingEvent {
    data class FileSelected(val uri: Uri) : ImportMappingEvent()
    data class ColumnMapped(val appField: String, val csvHeader: String) : ImportMappingEvent()
    object ExecuteImport : ImportMappingEvent()
    object DismissError : ImportMappingEvent()
}