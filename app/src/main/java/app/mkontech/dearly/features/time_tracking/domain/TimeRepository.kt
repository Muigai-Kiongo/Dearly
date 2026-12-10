package app.mkontech.dearly.features.time_tracking.domain

import app.mkontech.dearly.core.domain.model.TimeLog
import kotlinx.coroutines.flow.Flow

import kotlinx.coroutines.flow.StateFlow

interface TimeRepository {
    val activeTaskId: StateFlow<Int?>
    val elapsedSeconds: StateFlow<Long>
    
    fun getTimeLogsForTask(taskId: Int): Flow<List<TimeLog>>
    suspend fun startTimer(taskId: Int)
    suspend fun stopTimer(taskId: Int)
    fun getTotalDurationForTask(taskId: Int): Flow<Long>
    suspend fun getActiveTimeLog(taskId: Int): TimeLog?
    suspend fun getAnyActiveTimeLog(): TimeLog?
    fun updateElapsedSeconds(seconds: Long)
}
