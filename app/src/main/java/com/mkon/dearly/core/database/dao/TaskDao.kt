package com.mkon.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mkon.dearly.core.database.entity.TaskEntity
import com.mkon.dearly.core.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE clientId = :clientId ORDER BY status DESC, createdAt DESC")
    fun getTasksForClient(clientId: Int): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    // Quickly toggle a task without replacing the whole object
    @Query("UPDATE tasks SET status = :status WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Int, status: TaskStatus)

    @Query("UPDATE tasks SET scheduledDate = :scheduledDate WHERE id = :taskId")
    suspend fun updateTaskScheduledDate(taskId: Int, scheduledDate: Long?)

    @Query("UPDATE tasks SET isSuspended = :isSuspended WHERE id = :taskId")
    suspend fun updateTaskSuspended(taskId: Int, isSuspended: Boolean)

    // Get ONLY personal tasks (projectId is NULL)
    @Query("SELECT * FROM tasks WHERE projectId IS NULL ORDER BY createdAt DESC")
    fun getPersonalTasks(): Flow<List<TaskEntity>>

    // Get ONLY tasks for a specific project
    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY status DESC, createdAt DESC")
    fun getTasksForProject(projectId: Int): Flow<List<TaskEntity>>

    // Get ALL tasks, regardless of project
    @Query("SELECT * FROM tasks ORDER BY status DESC, createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Int): TaskEntity?

    @Query("UPDATE tasks SET startTime = :startTime WHERE id = :taskId")
    suspend fun updateStartTime(taskId: Int, startTime: Long?)

    @Query("UPDATE tasks SET accumulatedTime = :accumulatedTime, startTime = NULL WHERE id = :taskId")
    suspend fun stopTimer(taskId: Int, accumulatedTime: Long)

    @Query("UPDATE tasks SET invoiceId = :invoiceId WHERE id IN (:taskIds)")
    suspend fun markTasksAsInvoiced(taskIds: List<Int>, invoiceId: Int)

    @Query("SELECT * FROM tasks WHERE clientId = :clientId AND status = 'DONE' AND invoiceId IS NULL")
    fun getUnbilledCompletedTasksForClient(clientId: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE sprintId = :sprintId")
    fun getTasksForSprint(sprintId: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date OR status = 'IN_PROGRESS'")
    fun getTasksForDailyAgenda(date: Long): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)
}