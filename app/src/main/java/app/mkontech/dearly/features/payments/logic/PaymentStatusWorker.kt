package app.mkontech.dearly.features.payments.logic

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.features.payments.domain.PaymentMilestoneRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class PaymentStatusWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: PaymentMilestoneRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val now = System.currentTimeMillis()
            val milestones = repository.getAllMilestones().first()
            
            milestones.forEach { milestone ->
                if (milestone.status == PaymentStatus.PENDING && milestone.dueDate < now) {
                    repository.updateMilestoneStatus(milestone.id, PaymentStatus.OVERDUE)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "PaymentStatusUpdateWork"

        fun enqueuePeriodicWork(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<PaymentStatusWorker>(
                1, TimeUnit.HOURS
            ).setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build()
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
