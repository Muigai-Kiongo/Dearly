package app.mkontech.dearly.core.domain.mapper

import app.mkontech.dearly.core.database.entity.EventEntity
import app.mkontech.dearly.core.domain.model.Event

fun EventEntity.toDomain(): Event {
    return Event(
        id = id,
        title = title,
        description = description,
        startTime = startTime,
        endTime = endTime,
        location = location,
        createdAt = createdAt,
        repeatFrequency = repeatFrequency,
        reminderMinutesBefore = reminderMinutesBefore
    )
}

fun Event.toEntity(): EventEntity {
    return EventEntity(
        id = id,
        title = title,
        description = description,
        startTime = startTime,
        endTime = endTime,
        location = location,
        createdAt = createdAt,
        repeatFrequency = repeatFrequency,
        reminderMinutesBefore = reminderMinutesBefore
    )
}
