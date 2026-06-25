package tech.mkon.dearly.features.dashboard.ui

import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.PaymentMilestone
import tech.mkon.dearly.core.domain.model.Project
import tech.mkon.dearly.core.domain.model.Sprint
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.domain.model.TaskStatus
import java.time.LocalDate

data class DashboardState(
    val activeSprint: Sprint? = null,
    val projects: List<Project> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val events: List<Event> = emptyList(),
    val upcomingPayments: List<PaymentMilestone> = emptyList(),
    val totalPendingAmount: Double = 0.0,
    val totalPaidAmount: Double = 0.0,
    val totalBalanceAmount: Double = 0.0,
    val urgentTasks: List<Task> = emptyList(),
    val dailyAgenda: List<AgendaItem> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val activeTaskId: Int? = null,
    val elapsedSeconds: Long = 0L,
    val isLoading: Boolean = false,
    val exportSuccess: Boolean = false
)

sealed class AgendaItem {
    data class TaskItem(val task: Task, val isTracking: Boolean = false, val elapsedSeconds: Long = 0L) : AgendaItem()
    data class TaskDeadlineItem(val task: Task) : AgendaItem()
    data class EventItem(val event: Event) : AgendaItem()
    data class PaymentItem(val milestone: PaymentMilestone) : AgendaItem()
    data class AgileCheckupItem(val sprint: Sprint, val type: CheckupType) : AgendaItem()

    enum class CheckupType { START, END, DAILY }

    val sortTime: Long
        get() = when (this) {
            is TaskItem -> task.scheduledDate ?: 0L
            is TaskDeadlineItem -> task.deadline ?: 0L
            is EventItem -> event.startTime
            is PaymentItem -> milestone.dueDate
            is AgileCheckupItem -> if (type == CheckupType.START) sprint.startDate else sprint.endDate
        }
}

sealed interface DashboardEvent {
    data class OnDateSelected(val date: LocalDate) : DashboardEvent
    data class OnProjectClick(val projectId: Int) : DashboardEvent
    data class OnEventClick(val eventId: Int) : DashboardEvent
    data class OnTaskClick(val taskId: Int) : DashboardEvent
    data class OnTaskStatusChange(val taskId: Int, val newStatus: TaskStatus) : DashboardEvent
    data class OnExportData(val uri: android.net.Uri) : DashboardEvent
    object OnExportSuccessDismissed : DashboardEvent
}
