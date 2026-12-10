package app.mkontech.dearly.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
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
    private val _filter = MutableStateFlow(TaskFilter.TODO)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }

    private val filterFlow = combine(_searchQuery, _showBilled, _filter) { query, showBilled, f ->
        Triple(query, showBilled, f)
    }
    
    val state: StateFlow<TaskListState> = combine(
        taskRepository.getAllTasks(),
        timeRepository.activeTaskId,
        timeRepository.elapsedSeconds,
        filterFlow,
        tickerFlow
    ) { tasks, activeTaskId, elapsed, filters, _ ->
        val (query, showBilled, filter) = filters
        val today = java.time.LocalDate.now()
        fun dayOf(t: app.mkontech.dearly.core.domain.model.Task): java.time.LocalDate? =
            (t.scheduledDate ?: t.deadline)?.let { app.mkontech.dearly.features.events.logic.CalendarPushWorker.taskDay(it) }

        val filteredTasks = tasks
            .filter { 
                it.title.contains(query, ignoreCase = true) || 
                (it.description?.contains(query, ignoreCase = true) == true)
            }
            .filter {
                when (filter) {
                    TaskFilter.TODO -> it.status != TaskStatus.DONE
                    TaskFilter.TODAY -> it.status != TaskStatus.DONE && dayOf(it)?.let { d -> !d.isAfter(today) } == true
                    TaskFilter.DONE -> it.status == TaskStatus.DONE
                    TaskFilter.PERSONAL -> it.clients.isEmpty()
                    TaskFilter.ALL -> true
                }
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
            filter = filter,
            trackedMs = tasks.sumOf { it.accumulatedTime } + elapsed * 1000,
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
            is TaskListEvent.OnFilterChange -> _filter.value = event.filter
            TaskListEvent.OnToggleBilledFilter -> {
                _showBilled.value = !_showBilled.value
            }
            else -> {}
        }
    }
}
