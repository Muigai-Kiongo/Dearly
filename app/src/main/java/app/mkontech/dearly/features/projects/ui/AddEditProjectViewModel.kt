package app.mkontech.dearly.features.projects.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.core.navigation.AddEditProjectRoute
import app.mkontech.dearly.core.ui.form.Validators
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.ui.addedit.WorkType
import javax.inject.Inject

@HiltViewModel
class AddEditProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val clientRepository: ClientRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<AddEditProjectRoute>()
    val isEditMode = navArgs.projectId != null
    private var original: Project? = null

    var workType by mutableStateOf(WorkType.CLIENT)
    var title by mutableStateOf("")
    var selectedClients by mutableStateOf<List<Client>>(emptyList())
    var deadline by mutableStateOf<Long?>(null)
    var budget by mutableStateOf("")
    var showErrors by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var isSaved by mutableStateOf(false)
        private set

    val clients = clientRepository.getAllClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val titleError get() = if (showErrors) Validators.required(title, "Project name", 2) else null
    val clientsError get() =
        if (showErrors && workType == WorkType.CLIENT && selectedClients.isEmpty()) "Pick at least one client, or switch to Personal" else null
    val budgetError get() = if (showErrors && workType == WorkType.CLIENT) Validators.amount(budget, "Budget") else null
    val hasErrors get() = Validators.required(title, "Project name", 2) != null ||
        (workType == WorkType.CLIENT && (selectedClients.isEmpty() || Validators.amount(budget) != null))

    init {
        viewModelScope.launch {
            navArgs.projectId?.let { id ->
                projectRepository.getProjectById(id)?.let { p ->
                    original = p
                    title = p.title
                    selectedClients = p.clients
                    deadline = p.deadline
                    budget = p.totalFixedPrice?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()
                    workType = if (p.clients.isEmpty()) WorkType.PERSONAL else WorkType.CLIENT
                }
            } ?: run {
                val preset = navArgs.clientId?.let { clientRepository.getClientById(it) }
                if (preset != null) selectedClients = listOf(preset)
                // No clients at all yet: a new project can only be personal.
                else if (clientRepository.getAllClients().first().isEmpty()) workType = WorkType.PERSONAL
            }
        }
    }

    fun onWorkTypeChange(type: WorkType) {
        workType = type
        if (type == WorkType.PERSONAL) selectedClients = emptyList()
    }

    fun toggleClient(client: Client) {
        selectedClients = if (selectedClients.any { it.id == client.id })
            selectedClients.filterNot { it.id == client.id } else selectedClients + client
    }

    fun saveProject() {
        showErrors = true
        if (hasErrors || isSaving) return
        isSaving = true
        viewModelScope.launch {
            val personal = workType == WorkType.PERSONAL
            val base = original ?: Project(id = 0, title = "")
            projectRepository.addProject(
                base.copy(
                    title = title.trim(),
                    deadline = deadline,
                    totalFixedPrice = if (personal) null else Validators.parseAmount(budget),
                    clients = if (personal) emptyList() else selectedClients
                )
            )
            isSaving = false
            isSaved = true
        }
    }
}
