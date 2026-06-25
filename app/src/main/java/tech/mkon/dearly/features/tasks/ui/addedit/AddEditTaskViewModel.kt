package tech.mkon.dearly.features.tasks.ui.addedit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.navigation.AddEditTaskRoute
import tech.mkon.dearly.core.notification.ReminderWorker
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddEditTaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val clientRepository: ClientRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle,
    application: Application
) : AndroidViewModel(application) {

    private val navArgs = savedStateHandle.toRoute<AddEditTaskRoute>()

    private val _state = MutableStateFlow(AddEditTaskState())
    val state: StateFlow<AddEditTaskState> = _state.asStateFlow()

    init {
        // 1. Fetch clients and projects
        clientRepository.getAllClients()
            .onEach { clientList ->
                _state.update { 
                    it.copy(
                        clients = clientList,
                        selectedClients = if (it.selectedClients.isEmpty() && navArgs.clientId != null) {
                            clientList.filter { c -> c.id == navArgs.clientId }
                        } else it.selectedClients
                    ) 
                }
            }
            .launchIn(viewModelScope)

        projectRepository.getAllProjects()
            .onEach { projectList ->
                _state.update { 
                    it.copy(
                        projects = projectList,
                        selectedProject = it.selectedProject ?: projectList.find { p -> p.id == navArgs.projectId }
                    ) 
                }
            }
            .launchIn(viewModelScope)

        // 2. If editing, fetch existing task data
        navArgs.taskId?.let { id ->
            viewModelScope.launch {
                taskRepository.getTaskById(id)?.let { task ->
                    _state.update {
                        it.copy(
                            title = task.title,
                            description = task.description ?: "",
                            deadline = task.deadline,
                            scheduledDate = task.scheduledDate,
                            isBillable = task.isBillable,
                            billingMode = task.billingMode,
                            fixedPriceAmount = task.fixedPriceAmount?.toString() ?: "",
                            taskAmount = task.amount?.toString() ?: "",
                            selectedClients = task.clients,
                            selectedProject = it.projects.find { p -> p.id == task.projectId }
                        )
                    }
                }
            }
        }
    }

    fun onEvent(event: AddEditTaskEvent) {
        when (event) {
            is AddEditTaskEvent.OnTitleChange -> _state.update { it.copy(title = event.newTitle) }
            is AddEditTaskEvent.OnDescriptionChange -> _state.update { it.copy(description = event.newDescription) }
            is AddEditTaskEvent.OnDeadlineChange -> _state.update { it.copy(deadline = event.newDeadline) }
            is AddEditTaskEvent.OnClientsChanged -> {
                _state.update { it.copy(selectedClients = event.clients) }
            }
            is AddEditTaskEvent.OnProjectSelected -> {
                _state.update { 
                    it.copy(
                        selectedProject = event.project,
                        selectedClients = if (event.project != null) {
                            it.clients.filter { c -> event.project.clients.any { pc -> pc.id == c.id } }
                        } else it.selectedClients
                    ) 
                }
            }
            is AddEditTaskEvent.OnClientDropdownExpandedChange -> _state.update { it.copy(isClientDropdownExpanded = event.isExpanded) }
            is AddEditTaskEvent.OnProjectDropdownExpandedChange -> _state.update { it.copy(isProjectDropdownExpanded = event.isExpanded) }
            is AddEditTaskEvent.OnDatePickerVisibilityChange -> _state.update { it.copy(isDatePickerVisible = event.isVisible) }
            is AddEditTaskEvent.OnScheduledDatePickerVisibilityChange -> _state.update { it.copy(isScheduledDatePickerVisible = event.isVisible) }
            is AddEditTaskEvent.OnScheduledDateChange -> _state.update { it.copy(scheduledDate = event.newDate) }
            is AddEditTaskEvent.OnBillableChange -> _state.update { 
                it.copy(
                    isBillable = event.isBillable,
                    billingMode = if (event.isBillable) BillingMode.FIXED_PRICE else BillingMode.NON_BILLABLE
                ) 
            }
            is AddEditTaskEvent.OnBillingModeChange -> _state.update { it.copy(billingMode = event.newMode) }
            is AddEditTaskEvent.OnFixedPriceAmountChange -> _state.update { it.copy(fixedPriceAmount = event.amount) }
            is AddEditTaskEvent.OnTaskAmountChange -> _state.update { it.copy(taskAmount = event.amount) }
            is AddEditTaskEvent.OnSaveTaskClicked -> saveTask()
        }
    }

    private fun saveTask() {
        val currentTitle = _state.value.title
        if (currentTitle.isBlank()) return

        viewModelScope.launch {
            val taskToSave = Task(
                id = navArgs.taskId ?: 0,
                projectId = _state.value.selectedProject?.id ?: navArgs.projectId,
                title = currentTitle,
                description = _state.value.description,
                isBillable = _state.value.isBillable,
                billingMode = _state.value.billingMode,
                fixedPriceAmount = _state.value.fixedPriceAmount.toDoubleOrNull(),
                amount = _state.value.taskAmount.toDoubleOrNull(),
                deadline = _state.value.deadline,
                scheduledDate = _state.value.scheduledDate,
                createdAt = System.currentTimeMillis(),
                clients = _state.value.selectedClients
            )

            val taskId = taskRepository.addTask(taskToSave)
            
            // Schedule reminder if deadline is in the future
            taskToSave.deadline?.let { deadline ->
                val delay = deadline - System.currentTimeMillis()
                if (delay > 0) {
                    ReminderWorker.schedule(getApplication(), (navArgs.taskId ?: taskId.toInt()), delay)
                }
            }

            _state.update { it.copy(hasTaskBeenSaved = true) }
        }
    }
}