package com.mkon.dearly.features.dashboard.ui

import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.domain.model.Task
import java.time.LocalDate

data class DashboardState(
    val projects: List<Project> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val isLoading: Boolean = false
)

sealed interface DashboardEvent {
    data class OnDateSelected(val date: LocalDate) : DashboardEvent
    data class OnProjectClick(val projectId: Int) : DashboardEvent
}
