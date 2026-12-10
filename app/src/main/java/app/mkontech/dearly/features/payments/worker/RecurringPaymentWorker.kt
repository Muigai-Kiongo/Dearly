package app.mkontech.dearly.features.payments.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import app.mkontech.dearly.core.database.dao.PaymentMilestoneDao
import app.mkontech.dearly.core.database.dao.SubscriptionDao
import app.mkontech.dearly.core.database.entity.PaymentMilestoneEntity
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.core.domain.model.RepeatFrequency
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first

@HiltWorker
class RecurringPaymentWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val paymentMilestoneDao: PaymentMilestoneDao,
    private val subscriptionDao: SubscriptionDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        processMilestones()
        processSubscriptions()
        return Result.success()
    }

    private suspend fun processMilestones() {
        val allMilestones = paymentMilestoneDao.getAllMilestones().first()
        val today = LocalDate.now()

        allMilestones.filter { it.isRecurring && it.repeatFrequency != RepeatFrequency.NONE }.forEach { milestone ->
            val dueDate = Instant.ofEpochMilli(milestone.dueDate).atZone(ZoneId.systemDefault()).toLocalDate()

            if (dueDate.isBefore(today) || dueDate.isEqual(today)) {
                // Check if next milestone already exists
                val nextDueDate = when (milestone.repeatFrequency) {
                    RepeatFrequency.DAILY -> dueDate.plusDays(1)
                    RepeatFrequency.WEEKLY -> dueDate.plusWeeks(1)
                    RepeatFrequency.MONTHLY -> dueDate.plusMonths(1)
                    else -> dueDate
                }

                val nextDueDateMs = nextDueDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

                val existing = paymentMilestoneDao.findMilestone(
                    clientId = milestone.clientId,
                    projectId = milestone.projectId,
                    title = milestone.title,
                    date = nextDueDateMs
                )

                if (existing == null) {
                    val nextMilestone = milestone.copy(
                        id = 0,
                        dueDate = nextDueDateMs,
                        status = PaymentStatus.PENDING,
                        paidAmount = 0.0
                    )
                    paymentMilestoneDao.insertMilestone(nextMilestone)
                }
            }
        }
    }

    private suspend fun processSubscriptions() {
        val activeSubscriptions = subscriptionDao.getActiveSubscriptions().first()
        val today = LocalDate.now()

        activeSubscriptions.forEach { subscription ->
            val nextBillingDate = Instant.ofEpochMilli(subscription.nextBillingDate)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()

            if (nextBillingDate.isBefore(today) || nextBillingDate.isEqual(today)) {
                // Generate a milestone for this month's subscription
                val milestoneTitle = "Subscription Payment: ${nextBillingDate.month} ${nextBillingDate.year}"
                
                val existingMilestone = paymentMilestoneDao.findMilestone(
                    clientId = subscription.clientId,
                    projectId = null,
                    title = milestoneTitle,
                    date = subscription.nextBillingDate
                )

                if (existingMilestone == null) {
                    paymentMilestoneDao.insertMilestone(
                        PaymentMilestoneEntity(
                            projectId = null,
                            clientId = subscription.clientId,
                            amount = subscription.amount,
                            dueDate = subscription.nextBillingDate,
                            title = milestoneTitle,
                            status = PaymentStatus.PENDING
                        )
                    )
                }

                // Update next billing date
                val updatedBillingDate = nextBillingDate.plusMonths(1)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                
                subscriptionDao.updateNextBillingDate(subscription.id, updatedBillingDate)
            }
        }
    }
}
