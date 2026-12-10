package app.mkontech.dearly.core.domain.mapper

import app.mkontech.dearly.core.database.entity.TaskEntity
import app.mkontech.dearly.core.database.model.TaskWithClients
import app.mkontech.dearly.core.domain.model.Task

fun TaskEntity.toDomainModel(): Task {
    return Task(
        id = id,
        projectId = projectId,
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
        fixedPriceAmount = fixedPriceAmount,
        amount = amount,
        clients = emptyList()
    )
}

fun TaskWithClients.toDomainModel(): Task {
    return task.toDomainModel().copy(
        clients = clients.map { it.toDomainModel() }
    )
}

fun Task.toEntity(): TaskEntity {
    return TaskEntity(
        id = id,
        projectId = projectId,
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
        fixedPriceAmount = fixedPriceAmount,
        amount = amount
    )
}

fun List<TaskWithClients>.toDomainModelList(): List<Task> {
    return this.map { it.toDomainModel() }
}
