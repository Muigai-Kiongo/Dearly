package tech.mkon.dearly.features.events.ui

import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.Task

sealed class AgendaItem {
    abstract val id: String
    abstract val title: String
    abstract val timestamp: Long

    data class TaskItem(val task: Task) : AgendaItem() {
        override val id: String = "task_${task.id}"
        override val title: String = task.title
        override val timestamp: Long = task.scheduledDate ?: task.createdAt
    }

    data class EventItem(val event: Event) : AgendaItem() {
        override val id: String = "event_${event.id}"
        override val title: String = event.title
        override val timestamp: Long = event.startTime
    }
}
