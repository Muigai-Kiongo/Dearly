package app.mkontech.dearly.features.tasks.ui

import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus

data class TaskWithClient(
    val task: Task,
    val clientName: String? = null,
    val totalDuration: Long = 0L,
    val isTimerActive: Boolean = false,
    val isBilled: Boolean = false
)

enum class TaskFilter(val label: String) { TODO("To do"), TODAY("Today"), DONE("Done"), PERSONAL("Personal"), ALL("All") }

data class TaskListState(
    val filter: TaskFilter = TaskFilter.TODO,
    val trackedMs: Long = 0L,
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
    data class OnFilterChange(val filter: TaskFilter) : TaskListEvent
}
