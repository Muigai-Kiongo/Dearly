package app.mkontech.dearly.features.tasks.ui.addedit

import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.Project

/** Personal = your own to-dos (no client, never billed). Client = work for someone. */
enum class WorkType(val label: String) { PERSONAL("Personal"), CLIENT("Client work") }

data class AddEditTaskState(
    val isEditMode: Boolean = false,
    val workType: WorkType = WorkType.CLIENT,
    val title: String = "",
    val description: String = "",
    val deadline: Long? = null,
    val scheduledDate: Long? = null,
    val clients: List<Client> = emptyList(),
    val selectedClients: List<Client> = emptyList(),
    val projects: List<Project> = emptyList(),
    val selectedProject: Project? = null,
    val isBillable: Boolean = true,
    val price: String = "",
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val hasTaskBeenSaved: Boolean = false
) {
    /** Projects that fit the chosen work type (and clients, if any are picked). */
    val availableProjects: List<Project>
        get() = when (workType) {
            WorkType.PERSONAL -> projects.filter { it.clients.isEmpty() }
            WorkType.CLIENT -> projects.filter { p ->
                p.clients.isNotEmpty() &&
                    (selectedClients.isEmpty() || p.clients.any { pc -> selectedClients.any { it.id == pc.id } })
            }
        }
}

sealed interface AddEditTaskEvent {
    data class OnWorkTypeChange(val type: WorkType) : AddEditTaskEvent
    data class OnTitleChange(val newTitle: String) : AddEditTaskEvent
    data class OnDescriptionChange(val newDescription: String) : AddEditTaskEvent
    data class OnDeadlineChange(val newDeadline: Long?) : AddEditTaskEvent
    data class OnScheduledDateChange(val newDate: Long?) : AddEditTaskEvent
    data class OnToggleClient(val client: Client) : AddEditTaskEvent
    data class OnProjectSelected(val project: Project?) : AddEditTaskEvent
    data class OnBillableChange(val isBillable: Boolean) : AddEditTaskEvent
    data class OnPriceChange(val price: String) : AddEditTaskEvent
    object OnSaveTaskClicked : AddEditTaskEvent
}
