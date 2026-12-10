package app.mkontech.dearly.core.domain.mapper

import app.mkontech.dearly.core.database.entity.TimeLogEntity
import app.mkontech.dearly.core.domain.model.TimeLog

fun TimeLogEntity.toDomainModel(): TimeLog {
    return TimeLog(
        id = id,
        taskId = taskId,
        startTime = startTime,
        endTime = endTime,
        durationInSeconds = durationInSeconds,
        note = note
    )
}

fun TimeLog.toEntity(): TimeLogEntity {
    return TimeLogEntity(
        id = id,
        taskId = taskId,
        startTime = startTime,
        endTime = endTime,
        durationInSeconds = durationInSeconds,
        note = note
    )
}

fun List<TimeLogEntity>.toDomainModelList(): List<TimeLog> {
    return this.map { it.toDomainModel() }
}
