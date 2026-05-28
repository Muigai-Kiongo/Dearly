package com.mkon.dearly.features.tasks.domain

import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun getAllTasks(): Flow<List<Task>>
    suspend fun getTaskById(taskId: Int): Task?
    suspend fun addTask(task: Task): Long
    suspend fun deleteTask(task: Task)
    suspend fun updateTaskStatus(taskId: Int, status: TaskStatus)
    suspend fun updateTaskScheduledDate(taskId: Int, scheduledDate: Long?)
    suspend fun toggleTaskSuspended(taskId: Int, isSuspended: Boolean)
    suspend fun startTimer(taskId: Int)
    suspend fun stopTimer(taskId: Int)
    fun getUnbilledCompletedTasksForClient(clientId: Int): Flow<List<Task>>
    suspend fun markTasksAsInvoiced(taskIds: List<Int>, invoiceId: Int)
    suspend fun insertTasks(tasks: List<Task>)
    fun getTasksForSprint(sprintId: Int): Flow<List<Task>>
    fun getTasksForDailyAgenda(date: Long): Flow<List<Task>>
    fun getTasksForClient(clientId: Int): Flow<List<Task>>
}