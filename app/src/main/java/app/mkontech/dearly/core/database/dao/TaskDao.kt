package app.mkontech.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.mkontech.dearly.core.database.entity.TaskEntity
import app.mkontech.dearly.core.database.entity.TaskClientCrossRef
import app.mkontech.dearly.core.database.model.TaskWithClients
import app.mkontech.dearly.core.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction

@Dao
interface TaskDao {
    @Transaction
    @Query("""
        SELECT * FROM tasks 
        WHERE id IN (SELECT taskId FROM task_client_cross_ref WHERE clientId = :clientId)
        ORDER BY status DESC, createdAt DESC
    """)
    fun getTasksForClient(clientId: Int): Flow<List<TaskWithClients>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    // Edits must UPDATE: a REPLACE deletes the row first and the foreign-key
    // CASCADE then wipes this task's time logs.
    @androidx.room.Update
    suspend fun updateTask(task: TaskEntity)

    /** Frees an invoice's tasks so they can be billed again (used when the invoice is deleted). */
    @Query("UPDATE tasks SET invoiceId = NULL WHERE invoiceId = :invoiceId")
    suspend fun releaseInvoiceTasks(invoiceId: Int)

    @Query("UPDATE task_client_cross_ref SET invoiceId = NULL WHERE invoiceId = :invoiceId")
    suspend fun releaseInvoiceTaskLinks(invoiceId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskClientCrossRefs(crossRefs: List<TaskClientCrossRef>)

    @Query("DELETE FROM task_client_cross_ref WHERE taskId = :taskId")
    suspend fun deleteTaskClientCrossRefs(taskId: Int)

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
    @Transaction
    @Query("SELECT * FROM tasks WHERE projectId IS NULL ORDER BY createdAt DESC")
    fun getPersonalTasks(): Flow<List<TaskWithClients>>

    // Get ONLY tasks for a specific project
    @Transaction
    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY status DESC, createdAt DESC")
    fun getTasksForProject(projectId: Int): Flow<List<TaskWithClients>>

    // Get ALL tasks, regardless of project
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY status DESC, createdAt DESC")
    fun getAllTasks(): Flow<List<TaskWithClients>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate BETWEEN :start AND :end ORDER BY status DESC, createdAt DESC")
    fun getTasksForDateRange(start: Long, end: Long): Flow<List<TaskWithClients>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Int): TaskWithClients?

    @Query("UPDATE tasks SET startTime = :startTime WHERE id = :taskId")
    suspend fun updateStartTime(taskId: Int, startTime: Long?)

    @Query("UPDATE tasks SET accumulatedTime = :accumulatedTime, startTime = NULL WHERE id = :taskId")
    suspend fun stopTimer(taskId: Int, accumulatedTime: Long)

    @Query("UPDATE task_client_cross_ref SET invoiceId = :invoiceId WHERE taskId IN (:taskIds) AND clientId = :clientId")
    suspend fun markTasksAsInvoicedForClient(taskIds: List<Int>, clientId: Int, invoiceId: Int)

    @Transaction
    @Query("""
        SELECT * FROM tasks 
        WHERE id IN (SELECT taskId FROM task_client_cross_ref WHERE clientId = :clientId AND invoiceId IS NULL)
        AND status = 'DONE'
    """)
    fun getUnbilledCompletedTasksForClient(clientId: Int): Flow<List<TaskWithClients>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE sprintId = :sprintId")
    fun getTasksForSprint(sprintId: Int): Flow<List<TaskWithClients>>

    @Transaction
    @Query("""
        SELECT * FROM tasks 
        WHERE id IN (SELECT taskId FROM task_client_cross_ref WHERE invoiceId = :invoiceId)
    """)
    fun getTasksForInvoice(invoiceId: Int): Flow<List<TaskWithClients>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("SELECT id FROM tasks WHERE scheduledDate IS NOT NULL OR deadline IS NOT NULL")
    suspend fun getDatedTaskIds(): List<Int>

    /** Tasks that land on the calendar in a range: scheduled for it, or due in it. */
    @Transaction
    @Query("""
        SELECT * FROM tasks
        WHERE (scheduledDate BETWEEN :start AND :end)
           OR (scheduledDate IS NULL AND deadline BETWEEN :start AND :end)
        ORDER BY COALESCE(scheduledDate, deadline) ASC
    """)
    fun getCalendarTasks(start: Long, end: Long): Flow<List<TaskWithClients>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE status != 'DONE' AND scheduledDate IS NOT NULL ORDER BY scheduledDate ASC LIMIT 5")
    fun getUrgentTasks(): Flow<List<TaskWithClients>>
}