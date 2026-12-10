package app.mkontech.dearly.features.sprints.ui

import app.mkontech.dearly.core.domain.model.Sprint
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus

data class SprintBoardState(
    val activeSprint: Sprint? = null,
    val sprintTasks: List<Task> = emptyList(),
    val backlogTasks: List<Task> = emptyList(),
    val isLoading: Boolean = false
)

sealed interface SprintBoardEvent {
    data class OnTaskStatusChange(val taskId: Int, val newStatus: TaskStatus) : SprintBoardEvent
    data class OnAssignToSprint(val taskId: Int, val sprintId: Int?) : SprintBoardEvent
    data class OnToggleSprintActive(val sprintId: Int, val isActive: Boolean) : SprintBoardEvent
    object OnFinishSprint : SprintBoardEvent
}