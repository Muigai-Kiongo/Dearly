package com.mkon.dearly.core.domain.mapper

import com.mkon.dearly.core.database.entity.EventEntity
import com.mkon.dearly.core.domain.model.Event

fun EventEntity.toDomain(): Event {
    return Event(
        id = id,
        clientId = clientId,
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
        clientId = clientId,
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