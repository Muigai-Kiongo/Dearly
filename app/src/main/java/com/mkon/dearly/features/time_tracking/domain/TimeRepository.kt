package com.mkon.dearly.features.time_tracking.domain

import com.mkon.dearly.core.domain.model.TimeLog
import kotlinx.coroutines.flow.Flow

interface TimeRepository {
    fun getTimeLogsForTask(taskId: Int): Flow<List<TimeLog>>
    suspend fun startTimer(taskId: Int)
    suspend fun stopTimer(taskId: Int)
    fun getTotalDurationForTask(taskId: Int): Flow<Long>
    suspend fun getActiveTimeLog(taskId: Int): TimeLog?
}
