package app.mkontech.dearly.core.database.dao

import androidx.room.*
import app.mkontech.dearly.core.database.entity.TimeLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeLogDao {
    @Query("SELECT * FROM time_logs WHERE taskId = :taskId")
    fun getTimeLogsForTask(taskId: Int): Flow<List<TimeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeLog(timeLog: TimeLogEntity): Long

    @Update
    suspend fun updateTimeLog(timeLog: TimeLogEntity)

    @Delete
    suspend fun deleteTimeLog(timeLog: TimeLogEntity)

    @Query("SELECT * FROM time_logs WHERE taskId = :taskId AND endTime IS NULL LIMIT 1")
    suspend fun getActiveTimeLog(taskId: Int): TimeLogEntity?

    @Query("SELECT * FROM time_logs WHERE endTime IS NULL LIMIT 1")
    suspend fun getAnyActiveTimeLog(): TimeLogEntity?

    @Query("SELECT SUM(durationInSeconds) FROM time_logs WHERE taskId = :taskId")
    fun getTotalDurationForTask(taskId: Int): Flow<Long?>

    @Query("SELECT SUM(durationInSeconds) FROM time_logs WHERE taskId = :taskId")
    suspend fun getTotalDurationForTaskOnce(taskId: Int): Long?
}
