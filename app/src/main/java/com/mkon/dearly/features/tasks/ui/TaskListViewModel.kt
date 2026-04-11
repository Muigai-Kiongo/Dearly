package com.mkon.dearly.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    
    val state: StateFlow<TaskListState> = combine(
        taskRepository.getAllTasks(),
        clientRepository.getAllClients(),
        _searchQuery
    ) { tasks, clients, query ->
        val tasksWithClients = tasks
            .filter { 
                it.title.contains(query, ignoreCase = true) || 
                (it.description?.contains(query, ignoreCase = true) == true)
            }
            .map { task ->
                TaskWithClient(
                    task = task,
                    clientName = clients.find { it.id == task.clientId }?.name
                )
            }
        TaskListState(
            tasks = tasksWithClients,
            searchQuery = query,
            completedCount = tasks.count { it.isCompleted },
            pendingCount = tasks.count { !it.isCompleted },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskListState(isLoading = true)
    )

    fun onEvent(event: TaskListEvent) {
        when (event) {
            is TaskListEvent.OnTaskCheckedChange -> {
                viewModelScope.launch {
                    taskRepository.toggleTaskStatus(event.taskId, event.isCompleted)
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
            else -> {}
        }
    }
}
