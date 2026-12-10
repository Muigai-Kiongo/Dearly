package app.mkontech.dearly.features.tasks.ui.addedit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.domain.model.BillingMode
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.navigation.AddEditTaskRoute
import app.mkontech.dearly.core.notification.ReminderWorker
import app.mkontech.dearly.core.ui.form.Validators
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import javax.inject.Inject

@HiltViewModel
class AddEditTaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    clientRepository: ClientRepository,
    projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle,
    application: Application
) : AndroidViewModel(application) {

    private val navArgs = savedStateHandle.toRoute<AddEditTaskRoute>()

    /** The task being edited, so saving keeps status, timer, sprint, invoice, createdAt. */
    private var original: Task? = null

    private val _state = MutableStateFlow(AddEditTaskState(isEditMode = navArgs.taskId != null))
    val state: StateFlow<AddEditTaskState> = _state.asStateFlow()

    // ---- Validation (messages appear after the first save attempt) ----
    fun titleError(s: AddEditTaskState) = if (s.showErrors) Validators.required(s.title, "Title", 2) else null
    fun clientsError(s: AddEditTaskState) =
        if (s.showErrors && s.workType == WorkType.CLIENT && s.selectedClients.isEmpty())
            "Pick at least one client, or switch to Personal" else null
    fun priceError(s: AddEditTaskState) =
        if (s.showErrors && s.workType == WorkType.CLIENT && s.isBillable) Validators.amount(s.price, "Price") else null
    fun deadlineError(s: AddEditTaskState): String? {
        val d = s.deadline ?: return null
        val sch = s.scheduledDate ?: return null
        return if (d < sch) "Deadline is before the scheduled day" else null
    }
    private fun hasErrors(s: AddEditTaskState): Boolean {
        val v = s.copy(showErrors = true)
        return titleError(v) != null || clientsError(v) != null || priceError(v) != null || deadlineError(v) != null
    }

    init {
        clientRepository.getAllClients().onEach { list ->
            _state.update { st ->
                st.copy(
                    clients = list,
                    // No clients yet: a new task can only be personal.
                    workType = if (!st.isEditMode && list.isEmpty() && navArgs.clientId == null) WorkType.PERSONAL else st.workType,
                    selectedClients = if (st.selectedClients.isEmpty() && navArgs.clientId != null)
                        list.filter { it.id == navArgs.clientId } else st.selectedClients
                )
            }
        }.launchIn(viewModelScope)

        projectRepository.getAllProjects().onEach { list ->
            _state.update { st ->
                val preselected = st.selectedProject ?: list.find { it.id == (original?.projectId ?: navArgs.projectId) }
                st.copy(
                    projects = list,
                    selectedProject = preselected,
                    // Opened from a personal project → personal task.
                    workType = if (!st.isEditMode && navArgs.clientId == null && preselected != null && preselected.clients.isEmpty())
                        WorkType.PERSONAL else st.workType
                )
            }
        }.launchIn(viewModelScope)

        navArgs.taskId?.let { id ->
            viewModelScope.launch {
                taskRepository.getTaskById(id)?.let { task ->
                    original = task
                    _state.update { st ->
                        st.copy(
                            workType = if (task.clients.isEmpty()) WorkType.PERSONAL else WorkType.CLIENT,
                            title = task.title,
                            description = task.description.orEmpty(),
                            deadline = task.deadline,
                            scheduledDate = task.scheduledDate,
                            isBillable = task.isBillable && task.billingMode != BillingMode.NON_BILLABLE,
                            price = (task.amount ?: task.fixedPriceAmount)?.let { formatPlain(it) }.orEmpty(),
                            selectedClients = task.clients,
                            selectedProject = st.projects.find { it.id == task.projectId }
                        )
                    }
                }
            }
        }
    }

    fun onEvent(event: AddEditTaskEvent) {
        when (event) {
            is AddEditTaskEvent.OnWorkTypeChange -> _state.update {
                it.copy(
                    workType = event.type,
                    selectedClients = if (event.type == WorkType.PERSONAL) emptyList() else it.selectedClients,
                    // Drop a project that doesn't belong to the new type.
                    selectedProject = it.selectedProject?.takeIf { p -> (p.clients.isEmpty()) == (event.type == WorkType.PERSONAL) }
                )
            }
            is AddEditTaskEvent.OnTitleChange -> _state.update { it.copy(title = event.newTitle) }
            is AddEditTaskEvent.OnDescriptionChange -> _state.update { it.copy(description = event.newDescription) }
            is AddEditTaskEvent.OnDeadlineChange -> _state.update { it.copy(deadline = event.newDeadline) }
            is AddEditTaskEvent.OnScheduledDateChange -> _state.update { it.copy(scheduledDate = event.newDate) }
            is AddEditTaskEvent.OnToggleClient -> _state.update { st ->
                val selected = if (st.selectedClients.any { it.id == event.client.id })
                    st.selectedClients.filterNot { it.id == event.client.id } else st.selectedClients + event.client
                st.copy(selectedClients = selected)
            }
            is AddEditTaskEvent.OnProjectSelected -> _state.update { st ->
                st.copy(
                    selectedProject = event.project,
                    // Picking a client project brings its clients along.
                    selectedClients = if (event.project != null && event.project.clients.isNotEmpty() && st.selectedClients.isEmpty())
                        st.clients.filter { c -> event.project.clients.any { it.id == c.id } } else st.selectedClients
                )
            }
            is AddEditTaskEvent.OnBillableChange -> _state.update { it.copy(isBillable = event.isBillable) }
            is AddEditTaskEvent.OnPriceChange -> _state.update { it.copy(price = event.price.filter { c -> c.isDigit() || c == '.' || c == ',' }) }
            AddEditTaskEvent.OnSaveTaskClicked -> saveTask()
        }
    }

    private fun saveTask() {
        _state.update { it.copy(showErrors = true) }
        val s = _state.value
        if (hasErrors(s) || s.isSaving) return
        _state.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val personal = s.workType == WorkType.PERSONAL
            val billable = !personal && s.isBillable
            val price = if (billable) Validators.parseAmount(s.price) else null
            val base = original ?: Task(id = 0, title = "", createdAt = System.currentTimeMillis())
            val taskToSave = base.copy(
                projectId = s.selectedProject?.id,
                title = s.title.trim(),
                description = s.description.trim().ifBlank { null },
                isBillable = billable,
                billingMode = if (billable) BillingMode.FIXED_PRICE else BillingMode.NON_BILLABLE,
                fixedPriceAmount = price,
                amount = price,
                deadline = s.deadline,
                scheduledDate = s.scheduledDate,
                clients = if (personal) emptyList() else s.selectedClients
            )

            val taskId = taskRepository.addTask(taskToSave).toInt()

            taskToSave.deadline?.let { deadline ->
                val delay = deadline - System.currentTimeMillis()
                if (delay > 0) ReminderWorker.schedule(getApplication(), navArgs.taskId ?: taskId, delay)
            }
            _state.update { it.copy(isSaving = false, hasTaskBeenSaved = true) }
        }
    }

    private fun formatPlain(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
}
