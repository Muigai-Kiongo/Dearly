package com.mkon.dearly.features.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.features.events.domain.EventRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.sprints.domain.SprintRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import com.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import com.mkon.dearly.features.dashboard.ui.AgendaItem
import com.mkon.dearly.features.import_export.domain.CsvImportExportManager
import com.mkon.dearly.core.domain.model.PaymentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val sprintRepository: SprintRepository,
    private val paymentRepository: PaymentMilestoneRepository,
    private val csvManager: CsvImportExportManager
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    
    val state: StateFlow<DashboardState> = combine(
        projectRepository.getAllProjects(),
        taskRepository.getAllTasks(),
        eventRepository.getAllEvents(),
        sprintRepository.getActiveSprint(),
        paymentRepository.getAllMilestones(),
        _selectedDate
    ) { args: Array<Any?> ->
        val projects = args[0] as List<com.mkon.dearly.core.domain.model.Project>
        val tasks = args[1] as List<com.mkon.dearly.core.domain.model.Task>
        val events = args[2] as List<com.mkon.dearly.core.domain.model.Event>
        val activeSprint = args[3] as com.mkon.dearly.core.domain.model.Sprint?
        val payments = args[4] as List<com.mkon.dearly.core.domain.model.PaymentMilestone>
        val selectedDate = args[5] as LocalDate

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

        val filteredEvents = events.filter { event ->
            val eventDate = Instant.ofEpochMilli(event.startTime)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            eventDate == selectedDate
        }

        val selectedTimestamp = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val nextDayTimestamp = selectedDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        
        val dailyTasks = tasks.filter { 
            (it.scheduledDate != null && it.scheduledDate >= selectedTimestamp && it.scheduledDate < nextDayTimestamp) || 
            it.status == com.mkon.dearly.core.domain.model.TaskStatus.IN_PROGRESS
        }.map { AgendaItem.TaskItem(it) }

        val dailyEvents = events.filter { event ->
            val eventDate = Instant.ofEpochMilli(event.startTime)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            eventDate == selectedDate
        }.map { AgendaItem.EventItem(it) }

        val dailyPayments = payments.filter { payment ->
            val paymentDate = Instant.ofEpochMilli(payment.dueDate)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            paymentDate == selectedDate
        }.map { AgendaItem.PaymentItem(it) }

        val taskDeadlines = tasks.filter { task ->
            task.deadline?.let { deadline ->
                val deadlineDate = Instant.ofEpochMilli(deadline)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                deadlineDate == selectedDate
            } ?: false
        }.map { AgendaItem.TaskDeadlineItem(it) }

        val agileItems = mutableListOf<AgendaItem>()
        activeSprint?.let { sprint ->
            val startDate = Instant.ofEpochMilli(sprint.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
            val endDate = Instant.ofEpochMilli(sprint.endDate).atZone(ZoneId.systemDefault()).toLocalDate()

            if (startDate == selectedDate) {
                agileItems.add(AgendaItem.AgileCheckupItem(sprint, AgendaItem.CheckupType.START))
            }
            if (endDate == selectedDate) {
                agileItems.add(AgendaItem.AgileCheckupItem(sprint, AgendaItem.CheckupType.END))
            }
            if (!selectedDate.isBefore(startDate) && !selectedDate.isAfter(endDate)) {
                agileItems.add(AgendaItem.AgileCheckupItem(sprint, AgendaItem.CheckupType.DAILY))
            }
        }

        val combinedAgenda: List<AgendaItem> = (dailyTasks + dailyEvents + dailyPayments + taskDeadlines + agileItems)
            .sortedBy { it.sortTime }
        
        val upcomingPayments = payments.filter { it.status != PaymentStatus.PAID }
            .sortedBy { it.dueDate }
            .take(5)
        
        val totalPending = payments.filter { it.status != PaymentStatus.PAID }
            .sumOf { it.amount }

        DashboardState(
            activeSprint = activeSprint,
            projects = filteredProjects,
            tasks = filteredTasks,
            events = filteredEvents,
            upcomingPayments = upcomingPayments,
            totalPendingAmount = totalPending,
            dailyAgenda = combinedAgenda,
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
            is DashboardEvent.OnEventClick -> {
                // Handled via navigation callback in the UI layer
            }
            is DashboardEvent.OnTaskStatusChange -> {
                viewModelScope.launch {
                    taskRepository.updateTaskStatus(event.taskId, event.newStatus)
                }
            }
            is DashboardEvent.OnExportData -> {
                viewModelScope.launch {
                    try {
                        csvManager.exportData(event.uri)
                        _state.update { it.copy(exportSuccess = true) }
                    } catch (e: Exception) {
                        // Handle error
                    }
                }
            }
            DashboardEvent.OnExportSuccessDismissed -> {
                _state.update { it.copy(exportSuccess = false) }
            }
        }
    }

    private val _state = MutableStateFlow(DashboardState())
}
