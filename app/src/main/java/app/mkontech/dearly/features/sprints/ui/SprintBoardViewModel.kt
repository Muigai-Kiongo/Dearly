package app.mkontech.dearly.features.sprints.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.features.sprints.domain.SprintRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.core.domain.model.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SprintBoardViewModel @Inject constructor(
    private val sprintRepository: SprintRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    val state: StateFlow<SprintBoardState> = combine(
        sprintRepository.getActiveSprint(),
        taskRepository.getAllTasks()
    ) { activeSprint, allTasks ->
        SprintBoardState(
            activeSprint = activeSprint,
            sprintTasks = allTasks.filter { it.sprintId == activeSprint?.id },
            backlogTasks = allTasks.filter { it.sprintId == null },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SprintBoardState(isLoading = true)
    )

    fun onEvent(event: SprintBoardEvent) {
        viewModelScope.launch {
            when (event) {
                is SprintBoardEvent.OnTaskStatusChange -> {
                    taskRepository.updateTaskStatus(event.taskId, event.newStatus)
                }
                is SprintBoardEvent.OnAssignToSprint -> {
                    val task = taskRepository.getTaskById(event.taskId) ?: return@launch
                    taskRepository.addTask(task.copy(sprintId = event.sprintId))
                }
                is SprintBoardEvent.OnToggleSprintActive -> {
                    val sprint = sprintRepository.getSprintById(event.sprintId) ?: return@launch
                    sprintRepository.updateSprint(sprint.copy(isActive = event.isActive))
                }
                is SprintBoardEvent.OnFinishSprint -> {
                    finishActiveSprint()
                }
            }
        }
    }

    private suspend fun finishActiveSprint() {
        val activeSprint = state.value.activeSprint ?: return
        val sprintTasks = state.value.sprintTasks

        // 1. Move incomplete tasks back to backlog (clear sprintId)
        val incompleteTasks = sprintTasks.filter { it.status != TaskStatus.DONE }
        val updatedIncompleteTasks = incompleteTasks.map { it.copy(sprintId = null) }
        taskRepository.insertTasks(updatedIncompleteTasks)

        // 2. Deactivate the current sprint
        sprintRepository.updateSprint(activeSprint.copy(isActive = false))
    }
}