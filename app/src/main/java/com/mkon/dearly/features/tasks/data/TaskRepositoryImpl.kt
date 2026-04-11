package com.mkon.dearly.features.tasks.data

import com.mkon.dearly.core.database.dao.TaskDao
import com.mkon.dearly.core.database.entity.TaskEntity
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.features.tasks.domain.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getTaskById(taskId: Int): Task? {
        return taskDao.getTaskById(taskId)?.toDomainModel()
    }

    override suspend fun addTask(task: Task) {
        taskDao.insertTask(task.toEntity())
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
    }

    override suspend fun toggleTaskStatus(taskId: Int, isCompleted: Boolean) {
        taskDao.updateTaskStatus(taskId, isCompleted)
    }

    override suspend fun toggleTaskSuspended(taskId: Int, isSuspended: Boolean) {
        taskDao.updateTaskSuspended(taskId, isSuspended)
    }
}

fun TaskEntity.toDomainModel() = Task(
    id = id,
    projectId = projectId,
    clientId = clientId,
    title = title,
    description = description,
    isCompleted = isCompleted,
    isSuspended = isSuspended,
    deadline = deadline,
    createdAt = createdAt
)

fun Task.toEntity() = TaskEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    title = title,
    description = description,
    isCompleted = isCompleted,
    isSuspended = isSuspended,
    deadline = deadline,
    createdAt = createdAt
)
