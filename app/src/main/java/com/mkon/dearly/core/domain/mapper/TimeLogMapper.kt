package com.mkon.dearly.core.domain.mapper

import com.mkon.dearly.core.database.entity.TimeLogEntity
import com.mkon.dearly.core.domain.model.TimeLog

fun TimeLogEntity.toDomainModel(): TimeLog {
    return TimeLog(
        id = id,
        taskId = taskId,
        startTime = startTime,
        endTime = endTime,
        durationMillis = durationMillis
    )
}

fun TimeLog.toEntity(): TimeLogEntity {
    return TimeLogEntity(
        id = id,
        taskId = taskId,
        startTime = startTime,
        endTime = endTime,
        durationMillis = durationMillis
    )
}

fun List<TimeLogEntity>.toDomainModelList(): List<TimeLog> {
    return this.map { it.toDomainModel() }
}
