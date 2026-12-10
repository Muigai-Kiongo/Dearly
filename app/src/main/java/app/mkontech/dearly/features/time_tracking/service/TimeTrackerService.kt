package app.mkontech.dearly.features.time_tracking.service

import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import app.mkontech.dearly.MainActivity
import app.mkontech.dearly.R
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class TimeTrackerService : Service() {

    @Inject
    lateinit var repository: TimeRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tickerJob: Job? = null
    private var currentSeconds = 0L

    companion object {
        const val CHANNEL_ID = "time_tracker_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_TASK_ID = "EXTRA_TASK_ID"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == null) {
            recoverTracking()
        } else {
            when (intent.action) {
                ACTION_START -> {
                    val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
                    if (taskId != -1) {
                        startTracking(taskId)
                    }
                }
                ACTION_STOP -> {
                    stopTracking()
                }
            }
        }
        return START_STICKY
    }

    private fun recoverTracking() {
        serviceScope.launch {
            val activeLog = repository.getAnyActiveTimeLog()
            if (activeLog != null) {
                startTracking(activeLog.taskId)
            } else {
                stopSelf()
            }
        }
    }

    @SuppressLint("ForegroundServiceType")
    private fun startTracking(taskId: Int) {
        // If already tracking this task and ticker is running, do nothing
        if (repository.activeTaskId.value == taskId && tickerJob?.isActive == true) return

        tickerJob?.cancel()

        serviceScope.launch {
            repository.startTimer(taskId)
            val activeLog = repository.getActiveTimeLog(taskId)
            
            val initialSeconds = if (activeLog != null) {
                (System.currentTimeMillis() - activeLog.startTime) / 1000
            } else {
                0L
            }
            
            currentSeconds = Math.max(0, initialSeconds)
            repository.updateElapsedSeconds(currentSeconds)

            withContext(Dispatchers.Main) {
                val notification = buildNotification(formatTime(currentSeconds))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                tickerJob = serviceScope.launch {
                    while (isActive) {
                        delay(1000)
                        currentSeconds += 1
                        repository.updateElapsedSeconds(currentSeconds)
                        updateNotification(formatTime(currentSeconds))
                    }
                }
            }
        }
    }

    private fun stopTracking() {
        serviceScope.launch {
            val taskId = repository.activeTaskId.value ?: repository.getAnyActiveTimeLog()?.taskId
            if (taskId != null) {
                repository.stopTimer(taskId)
            }
            withContext(Dispatchers.Main) {
                tickerJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun updateNotification(timeText: String) {
        val notification = buildNotification(timeText)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(timeText: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimeTrackerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Tracking Time")
            .setContentText(timeText)
            .setSmallIcon(R.drawable.ic_stat_dearly)
            .setOngoing(true)
            .setSilent(true) // Don't make noise on every update
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_stat_dearly, "Stop", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Time Tracker",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active time tracking session"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun formatTime(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
