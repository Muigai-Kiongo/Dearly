package com.mkon.dearly.features.tasks.domain

import com.mkon.dearly.core.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun getAllTasks(): Flow<List<Task>>
    suspend fun getTaskById(taskId: Int): Task?
    suspend fun addTask(task: Task)
    suspend fun deleteTask(task: Task)
    suspend fun toggleTaskStatus(taskId: Int, isCompleted: Boolean)
    suspend fun toggleTaskSuspended(taskId: Int, isSuspended: Boolean)
}