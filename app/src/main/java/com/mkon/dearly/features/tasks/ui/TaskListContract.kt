package com.mkon.dearly.features.tasks.ui

import com.mkon.dearly.core.domain.model.Task

data class TaskWithClient(
    val task: Task,
    val clientName: String? = null
)

data class TaskListState(
    val tasks: List<TaskWithClient> = emptyList(),
    val searchQuery: String = "",
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val isLoading: Boolean = false
)

sealed interface TaskListEvent {
    data class OnTaskCheckedChange(val taskId: Int, val isCompleted: Boolean) : TaskListEvent
    data class OnTaskSuspendedChange(val taskId: Int, val isSuspended: Boolean) : TaskListEvent
    data class OnDeleteTask(val task: Task) : TaskListEvent
    data class OnSearchQueryChange(val query: String) : TaskListEvent
    object OnAddTaskClicked : TaskListEvent
    object OnViewClientsClicked : TaskListEvent
    object OnViewProjectsClicked : TaskListEvent
    data class OnTaskClick(val taskId: Int) : TaskListEvent
}
