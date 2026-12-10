package app.mkontech.dearly

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.HiltAndroidApp
import app.mkontech.dearly.features.payments.worker.RecurringPaymentWorker
import app.mkontech.dearly.features.events.logic.CalendarSyncScheduler
import app.mkontech.dearly.features.settings.domain.SettingsRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class DearlyApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        setupRecurringPayments()
        initializeSyncTasks()
        app.mkontech.dearly.core.notification.DeadlineCheckWorker.schedule(this)
    }

    private fun setupRecurringPayments() {
        val workRequest = PeriodicWorkRequestBuilder<RecurringPaymentWorker>(
            1, TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "recurring_payments",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    private fun initializeSyncTasks() {
        // Initialize sync based on current settings
        CoroutineScope(Dispatchers.IO).launch {
            val state = settingsRepository.settingsState.first()
            if (state.connectedGoogleEmail != null && state.isCalendarSyncEnabled) {
                CalendarSyncScheduler.scheduleCalendarSync(this@DearlyApplication)
            } else {
                CalendarSyncScheduler.cancelCalendarSync(this@DearlyApplication)
            }
        }
    }
}
