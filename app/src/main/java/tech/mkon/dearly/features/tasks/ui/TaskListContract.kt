package tech.mkon.dearly.features.tasks.ui

import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.domain.model.TaskStatus

data class TaskWithClient(
    val task: Task,
    val clientName: String? = null,
    val totalDuration: Long = 0L,
    val isTimerActive: Boolean = false,
    val isBilled: Boolean = false
)

data class TaskListState(
    val tasks: List<TaskWithClient> = emptyList(),
    val searchQuery: String = "",
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val isLoading: Boolean = false,
    val showBilled: Boolean = false
)

sealed interface TaskListEvent {
    data class OnTaskStatusChange(val taskId: Int, val status: TaskStatus) : TaskListEvent
    data class OnTaskSuspendedChange(val taskId: Int, val isSuspended: Boolean) : TaskListEvent
    data class OnDeleteTask(val task: Task) : TaskListEvent
    data class OnSearchQueryChange(val query: String) : TaskListEvent
    data class OnToggleTimer(val taskId: Int) : TaskListEvent
    object OnAddTaskClicked : TaskListEvent
    object OnViewClientsClicked : TaskListEvent
    object OnViewProjectsClicked : TaskListEvent
    data class OnTaskClick(val taskId: Int) : TaskListEvent
    object OnToggleBilledFilter : TaskListEvent
}
