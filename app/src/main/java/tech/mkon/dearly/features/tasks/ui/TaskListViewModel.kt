package tech.mkon.dearly.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.domain.model.TaskStatus
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import tech.mkon.dearly.features.time_tracking.domain.TimeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val clientRepository: ClientRepository,
    private val timeRepository: TimeRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _showBilled = MutableStateFlow(false)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }

    private val filterFlow = _searchQuery.combine(_showBilled) { query, showBilled ->
        query to showBilled
    }
    
    val state: StateFlow<TaskListState> = combine(
        taskRepository.getAllTasks(),
        timeRepository.activeTaskId,
        timeRepository.elapsedSeconds,
        filterFlow,
        tickerFlow
    ) { tasks, activeTaskId, elapsed, filters, _ ->
        val (query, showBilled) = filters

        val filteredTasks = tasks
            .filter { 
                it.title.contains(query, ignoreCase = true) || 
                (it.description?.contains(query, ignoreCase = true) == true)
            }
            .filter { 
                if (showBilled) true else it.invoiceId == null 
            }

        val tasksWithClients = filteredTasks
            .map { task ->
                val isActive = activeTaskId == task.id
                val totalDuration = if (isActive) {
                    task.accumulatedTime + (elapsed * 1000)
                } else {
                    task.accumulatedTime
                }
                
                TaskWithClient(
                    task = task,
                    clientName = task.clients.firstOrNull()?.name,
                    totalDuration = totalDuration,
                    isTimerActive = isActive,
                    isBilled = task.invoiceId != null
                )
            }
        TaskListState(
            tasks = tasksWithClients,
            searchQuery = query,
            showBilled = showBilled,
            completedCount = tasks.count { it.status == TaskStatus.DONE },
            pendingCount = tasks.count { it.status != TaskStatus.DONE },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskListState(isLoading = true)
    )

    fun onEvent(event: TaskListEvent) {
        when (event) {
            is TaskListEvent.OnTaskStatusChange -> {
                viewModelScope.launch {
                    taskRepository.updateTaskStatus(event.taskId, event.status)
                }
            }
            is TaskListEvent.OnTaskSuspendedChange -> {
                viewModelScope.launch {
                    taskRepository.toggleTaskSuspended(event.taskId, event.isSuspended)
                }
            }
            is TaskListEvent.OnDeleteTask -> {
                viewModelScope.launch {
                    taskRepository.deleteTask(event.task)
                }
            }
            is TaskListEvent.OnSearchQueryChange -> {
                _searchQuery.value = event.query
            }
            TaskListEvent.OnToggleBilledFilter -> {
                _showBilled.value = !_showBilled.value
            }
            else -> {}
        }
    }
}
