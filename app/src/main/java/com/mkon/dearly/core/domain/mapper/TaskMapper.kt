package com.mkon.dearly.core.domain.mapper

import com.mkon.dearly.core.database.entity.TaskEntity
import com.mkon.dearly.core.domain.model.Task

fun TaskEntity.toDomainModel(): Task {
    return Task(
        id = id,
        projectId = projectId,
        clientId = clientId,
        invoiceId = invoiceId,
        title = title,
        description = description,
        isCompleted = isCompleted,
        isSuspended = isSuspended,
        isBillable = isBillable,
        startTime = startTime,
        accumulatedTime = accumulatedTime,
        deadline = deadline,
        createdAt = createdAt,
        billingMode = billingMode,
        fixedPriceAmount = fixedPriceAmount
    )
}

fun Task.toEntity(): TaskEntity {
    return TaskEntity(
        id = id,
        projectId = projectId,
        clientId = clientId,
        sprintId = sprintId,
        invoiceId = invoiceId,
        title = title,
        description = description,
        status = status,
        isCompleted = isCompleted,
        scheduledDate = scheduledDate,
        isSuspended = isSuspended,
        isBillable = isBillable,
        startTime = startTime,
        accumulatedTime = accumulatedTime,
        deadline = deadline,
        createdAt = createdAt,
        billingMode = billingMode,
        fixedPriceAmount = fixedPriceAmount
    )
}

fun List<TaskEntity>.toDomainModelList(): List<Task> {
    return this.map { it.toDomainModel() }
}
