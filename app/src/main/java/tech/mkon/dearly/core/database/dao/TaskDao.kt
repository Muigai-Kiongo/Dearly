package tech.mkon.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import tech.mkon.dearly.core.database.entity.TaskEntity
import tech.mkon.dearly.core.database.entity.TaskClientCrossRef
import tech.mkon.dearly.core.database.model.TaskWithClients
import tech.mkon.dearly.core.domain.model.TaskStatus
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

    @Transaction
    @Query("SELECT * FROM tasks WHERE status != 'DONE' AND scheduledDate IS NOT NULL ORDER BY scheduledDate ASC LIMIT 5")
    fun getUrgentTasks(): Flow<List<TaskWithClients>>
}