package com.mkon.dearly.features.time_tracking.data

import com.mkon.dearly.core.database.dao.TimeLogDao
import com.mkon.dearly.core.database.entity.TimeLogEntity
import com.mkon.dearly.core.domain.mapper.toDomainModel
import com.mkon.dearly.core.domain.mapper.toDomainModelList
import com.mkon.dearly.core.domain.model.TimeLog
import com.mkon.dearly.features.time_tracking.domain.TimeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TimeRepositoryImpl @Inject constructor(
    private val timeLogDao: TimeLogDao
) : TimeRepository {

    override fun getTimeLogsForTask(taskId: Int): Flow<List<TimeLog>> {
        return timeLogDao.getTimeLogsForTask(taskId).map { it.toDomainModelList() }
    }

    override suspend fun startTimer(taskId: Int) {
        val activeLog = timeLogDao.getActiveTimeLog(taskId)
        if (activeLog == null) {
            timeLogDao.insertTimeLog(
                TimeLogEntity(
                    taskId = taskId,
                    startTime = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun stopTimer(taskId: Int) {
        val activeLog = timeLogDao.getActiveTimeLog(taskId)
        if (activeLog != null) {
            val endTime = System.currentTimeMillis()
            val duration = endTime - activeLog.startTime
            timeLogDao.updateTimeLog(
                activeLog.copy(
                    endTime = endTime,
                    durationMillis = duration
                )
            )
        }
    }

    override fun getTotalDurationForTask(taskId: Int): Flow<Long> {
        return timeLogDao.getTotalDurationForTask(taskId).map { it ?: 0L }
    }

    override suspend fun getActiveTimeLog(taskId: Int): TimeLog? {
        return timeLogDao.getActiveTimeLog(taskId)?.toDomainModel()
    }
}
