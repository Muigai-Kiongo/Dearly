package app.mkontech.dearly.features.time_tracking.data

import app.mkontech.dearly.core.database.dao.TimeLogDao
import app.mkontech.dearly.core.database.entity.TimeLogEntity
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.core.domain.mapper.toDomainModelList
import app.mkontech.dearly.core.domain.model.TimeLog
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeRepositoryImpl @Inject constructor(
    private val timeLogDao: TimeLogDao,
    private val taskDao: app.mkontech.dearly.core.database.dao.TaskDao
) : TimeRepository {

    private val _activeTaskId = MutableStateFlow<Int?>(null)
    override val activeTaskId: StateFlow<Int?> = _activeTaskId.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    override val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    override fun getTimeLogsForTask(taskId: Int): Flow<List<TimeLog>> {
        return timeLogDao.getTimeLogsForTask(taskId).map { it.toDomainModelList() }
    }

    override suspend fun startTimer(taskId: Int) {
        val activeLog = timeLogDao.getActiveTimeLog(taskId)
        if (activeLog == null) {
            val now = System.currentTimeMillis()
            timeLogDao.insertTimeLog(
                TimeLogEntity(
                    taskId = taskId,
                    startTime = now
                )
            )
            taskDao.updateStartTime(taskId, now)
        }
        _activeTaskId.value = taskId
        // Initial elapsed seconds if resuming
        val log = timeLogDao.getActiveTimeLog(taskId)
        _elapsedSeconds.value = if (log != null) (System.currentTimeMillis() - log.startTime) / 1000 else 0L
    }

    override suspend fun stopTimer(taskId: Int) {
        val activeLog = timeLogDao.getActiveTimeLog(taskId)
        if (activeLog != null) {
            val endTime = System.currentTimeMillis()
            val durationInSeconds = (endTime - activeLog.startTime) / 1000
            timeLogDao.updateTimeLog(
                activeLog.copy(
                    endTime = endTime,
                    durationInSeconds = durationInSeconds
                )
            )
            val totalSeconds = timeLogDao.getTotalDurationForTaskOnce(taskId) ?: 0L
            taskDao.stopTimer(taskId, totalSeconds * 1000)
        } else {
            taskDao.updateStartTime(taskId, null)
        }
        _activeTaskId.value = null
        _elapsedSeconds.value = 0L
    }

    override fun getTotalDurationForTask(taskId: Int): Flow<Long> {
        return timeLogDao.getTotalDurationForTask(taskId).map { it ?: 0L }
    }

    override suspend fun getActiveTimeLog(taskId: Int): TimeLog? {
        return timeLogDao.getActiveTimeLog(taskId)?.toDomainModel()
    }

    override suspend fun getAnyActiveTimeLog(): TimeLog? {
        return timeLogDao.getAnyActiveTimeLog()?.toDomainModel()?.also {
            _activeTaskId.value = it.taskId
        }
    }

    override fun updateElapsedSeconds(seconds: Long) {
        _elapsedSeconds.value = seconds
    }
}
