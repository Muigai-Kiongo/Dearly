package com.mkon.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mkon.dearly.core.database.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    // Quickly toggle a task without replacing the whole object
    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Int, isCompleted: Boolean)

    @Query("UPDATE tasks SET isSuspended = :isSuspended WHERE id = :taskId")
    suspend fun updateTaskSuspended(taskId: Int, isSuspended: Boolean)

    // Get ONLY personal tasks (projectId is NULL)
    @Query("SELECT * FROM tasks WHERE projectId IS NULL ORDER BY createdAt DESC")
    fun getPersonalTasks(): Flow<List<TaskEntity>>

    // Get ONLY tasks for a specific project
    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY isCompleted ASC, createdAt DESC")
    fun getTasksForProject(projectId: Int): Flow<List<TaskEntity>>

    // Get ALL tasks, regardless of project
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Int): TaskEntity?
}