package com.mkon.dearly.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.domain.model.TaskStatus
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import com.mkon.dearly.features.time_tracking.domain.TimeRepository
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
    
    val state: StateFlow<TaskListState> = combine(
        taskRepository.getAllTasks(),
        clientRepository.getAllClients(),
        _searchQuery,
        _showBilled,
        tickerFlow
    ) { tasks, clients, query, showBilled, now ->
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
                val activeSessionDuration = task.startTime?.let { now - it } ?: 0L
                val totalDuration = task.accumulatedTime + activeSessionDuration
                
                TaskWithClient(
                    task = task,
                    clientName = clients.find { it.id == task.clientId }?.name,
                    totalDuration = totalDuration,
                    isTimerActive = task.startTime != null,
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
            is TaskListEvent.OnToggleTimer -> {
                viewModelScope.launch {
                    val task = taskRepository.getTaskById(event.taskId)
                    if (task?.startTime != null) {
                        taskRepository.stopTimer(event.taskId)
                    } else {
                        taskRepository.startTimer(event.taskId)
                    }
                }
            }
            TaskListEvent.OnToggleBilledFilter -> {
                _showBilled.value = !_showBilled.value
            }
            else -> {}
        }
    }
}
