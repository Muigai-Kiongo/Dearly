package com.mkon.dearly.features.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    
    val state: StateFlow<DashboardState> = combine(
        projectRepository.getAllProjects(),
        taskRepository.getAllTasks(),
        _selectedDate
    ) { projects, tasks, selectedDate ->
        val filteredProjects = projects.filter { project ->
            project.deadline?.let { deadlineMs ->
                val deadlineDate = Instant.ofEpochMilli(deadlineMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                deadlineDate == selectedDate
            } ?: false
        }

        val filteredTasks = tasks.filter { task ->
            task.deadline?.let { deadlineMs ->
                val deadlineDate = Instant.ofEpochMilli(deadlineMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                deadlineDate == selectedDate
            } ?: false
        }
        
        DashboardState(
            projects = filteredProjects,
            tasks = filteredTasks,
            selectedDate = selectedDate,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardState(isLoading = true)
    )

    fun onEvent(event: DashboardEvent) {
        when (event) {
            is DashboardEvent.OnDateSelected -> {
                _selectedDate.value = event.date
            }
            is DashboardEvent.OnProjectClick -> {
                // Handled via navigation callback in the UI layer
            }
        }
    }
}
