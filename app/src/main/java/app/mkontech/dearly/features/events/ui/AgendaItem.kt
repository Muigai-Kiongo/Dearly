package app.mkontech.dearly.features.events.ui

import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.features.events.logic.CalendarPushWorker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed class AgendaItem {
    abstract val id: String
    abstract val title: String
    abstract val timestamp: Long
    abstract val day: LocalDate

    data class TaskItem(val task: Task) : AgendaItem() {
        override val id: String = "task_${task.id}"
        override val title: String = task.title
        override val timestamp: Long = task.scheduledDate ?: task.deadline ?: task.createdAt
        override val day: LocalDate = CalendarPushWorker.taskDay(timestamp) ?: LocalDate.now()
        /** Shown on its deadline because it has no scheduled day. */
        val isDueOnly: Boolean = task.scheduledDate == null && task.deadline != null
        val isDone: Boolean = task.status == TaskStatus.DONE
    }

    data class EventItem(val event: Event) : AgendaItem() {
        override val id: String = "event_${event.id}"
        override val title: String = event.title
        override val timestamp: Long = event.startTime
        override val day: LocalDate = Instant.ofEpochMilli(event.startTime).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}

enum class AgendaFilter(val label: String) { ALL("All"), EVENTS("Events"), TASKS("Tasks") }
