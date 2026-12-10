package app.mkontech.dearly.features.events.logic

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object CalendarSyncScheduler {
    const val CALENDAR_SYNC_WORK_NAME = "mkon_calendar_sync"

    fun scheduleCalendarSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<GoogleCalendarSyncWorker>(
            15, TimeUnit.MINUTES
        ).setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            CALENDAR_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun cancelCalendarSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(CALENDAR_SYNC_WORK_NAME)
    }

    /** One immediate pull, e.g. from the "Sync now" button or the widget's refresh. */
    fun syncNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<GoogleCalendarSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("${CALENDAR_SYNC_WORK_NAME}_now", ExistingWorkPolicy.REPLACE, request)
    }
}
