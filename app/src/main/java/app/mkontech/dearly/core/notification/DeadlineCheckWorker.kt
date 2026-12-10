package app.mkontech.dearly.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Looks for task deadlines that are due today, due tomorrow or overdue, and invoices
 * that are past due, and raises one reminder per stage. Runs hourly and whenever the
 * app comes to the front; the dedupe keys stop repeats.
 */
@HiltWorker
class DeadlineCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val tasks: TaskRepository,
    private val invoices: InvoiceRepository,
    private val notifier: AppNotifier
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = dayIndex(System.currentTimeMillis())
        val time = SimpleDateFormat("h:mm a", Locale.getDefault())

        tasks.getAllTasks().first()
            .filter { !it.isCompleted && it.status != TaskStatus.DONE && it.deadline != null }
            .forEach { task ->
                val deadline = task.deadline!!
                val day = dayIndex(deadline)
                val hasTime = !isMidnight(deadline)
                val at = if (hasTime) " at ${time.format(Date(deadline))}" else ""
                when {
                    day == today && (!hasTime || deadline > System.currentTimeMillis()) -> notifier.post(
                        NotificationKind.DUE_TODAY, "Due today: ${task.title}",
                        "This task is due today$at.", task.id, "due_today_${task.id}_$deadline"
                    )
                    day == today + 1 -> notifier.post(
                        NotificationKind.DUE_TOMORROW, "Due tomorrow: ${task.title}",
                        "This task is due tomorrow$at.", task.id, "due_tomorrow_${task.id}_$deadline"
                    )
                    deadline < System.currentTimeMillis() && day >= today - 7 -> {
                        val late = today - day
                        val ago = when (late) { 0 -> "earlier today"; 1 -> "yesterday"; else -> "$late days ago" }
                        notifier.post(
                            NotificationKind.OVERDUE, "Overdue: ${task.title}",
                            "This task was due $ago.", task.id, "overdue_${task.id}_$deadline"
                        )
                    }
                }
            }

        invoices.getAllInvoices().first()
            .filter { (it.status == InvoiceStatus.SENT || it.status == InvoiceStatus.OVERDUE) && it.dueDate != null }
            .filter { dayIndex(it.dueDate!!) < today }
            .forEach { inv ->
                notifier.post(
                    NotificationKind.INVOICE_OVERDUE, "Invoice #${inv.id} is past due",
                    "It was due ${SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(inv.dueDate!!))}. Send the client a reminder.",
                    inv.id, "invoice_overdue_${inv.id}_${inv.dueDate}"
                )
            }
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "deadline_check"
        private const val NOW = "deadline_check_now"

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DeadlineCheckWorker>(1, TimeUnit.HOURS).build()
            )
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<DeadlineCheckWorker>().build()
            )
        }

        /** Local calendar day number, so "tomorrow" works across month and year ends. */
        private fun dayIndex(millis: Long): Int =
            ((millis + java.util.TimeZone.getDefault().getOffset(millis)) / TimeUnit.DAYS.toMillis(1)).toInt()

        private fun isMidnight(millis: Long): Boolean {
            val c = Calendar.getInstance().apply { timeInMillis = millis }
            return c.get(Calendar.HOUR_OF_DAY) == 0 && c.get(Calendar.MINUTE) == 0
        }
    }
}
