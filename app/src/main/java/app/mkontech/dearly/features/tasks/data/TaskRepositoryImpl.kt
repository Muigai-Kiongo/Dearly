package app.mkontech.dearly.features.tasks.data

import app.mkontech.dearly.core.database.dao.PaymentMilestoneDao
import app.mkontech.dearly.core.database.dao.TaskDao
import app.mkontech.dearly.core.database.entity.PaymentMilestoneEntity
import app.mkontech.dearly.core.database.entity.TaskClientCrossRef
import app.mkontech.dearly.core.database.entity.TaskEntity
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.core.domain.mapper.toDomainModelList
import app.mkontech.dearly.core.domain.mapper.toEntity
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.widget.WidgetUpdateHelper
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import app.mkontech.dearly.features.events.logic.CalendarPushWorker

class TaskRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskDao: TaskDao,
    private val paymentMilestoneDao: PaymentMilestoneDao,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : TaskRepository {

    private val scope = CoroutineScope(Dispatchers.IO)

    private fun updateWidget() {
        scope.launch {
            widgetUpdateHelper.updateWidgets()
        }
    }

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { it.toDomainModelList() }
    }

    override suspend fun getTaskById(taskId: Int): Task? {
        return taskDao.getTaskById(taskId)?.toDomainModel()
    }

    override suspend fun addTask(task: Task): Long {
        val taskId = if (task.id != 0 && taskDao.getTaskById(task.id) != null) {
            taskDao.updateTask(task.toEntity())
            task.id.toLong()
        } else {
            taskDao.insertTask(task.toEntity())
        }
        
        // Handle cross-refs
        taskDao.deleteTaskClientCrossRefs(taskId.toInt())
        val crossRefs = task.clients.map { client ->
            TaskClientCrossRef(taskId = taskId.toInt(), clientId = client.id)
        }
        taskDao.insertTaskClientCrossRefs(crossRefs)

        updateWidget()
        CalendarPushWorker.syncTask(context, taskId.toInt())
        return taskId
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
        updateWidget()
        CalendarPushWorker.removeTask(context, task.id)
    }

    override suspend fun updateTaskStatus(taskId: Int, status: TaskStatus) {
        val taskWithClients = taskDao.getTaskById(taskId) ?: return
        val oldStatus = taskWithClients.task.status
        
        taskDao.updateTaskStatus(taskId, status)
        updateWidget()
        if ((oldStatus == TaskStatus.DONE) != (status == TaskStatus.DONE)) CalendarPushWorker.syncTask(context, taskId)

        // Automatic Billing Logic
        if (taskWithClients.task.isBillable && taskWithClients.clients.isNotEmpty()) {
            val totalAmount = taskWithClients.task.amount ?: taskWithClients.task.fixedPriceAmount ?: 0.0
            if (totalAmount > 0) {
                taskWithClients.clients.forEach { client ->
                    if (oldStatus != TaskStatus.DONE && status == TaskStatus.DONE) {
                        // Task marked as DONE -> Add to milestone
                        updateAutomaticMilestone(client.id, totalAmount)
                    } else if (oldStatus == TaskStatus.DONE && status != TaskStatus.DONE) {
                        // Task moved back from DONE -> Subtract from milestone
                        updateAutomaticMilestone(client.id, -totalAmount)
                    }
                }
            }
        }
    }

    private suspend fun updateAutomaticMilestone(clientId: Int, amountChange: Double) {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val title = "Pending Automatic Due"
        val existing = paymentMilestoneDao.findMilestone(clientId, null, title, today)

        if (existing != null) {
            val newAmount = existing.amount + amountChange
            if (newAmount <= 0) {
                paymentMilestoneDao.deleteMilestone(existing)
            } else {
                paymentMilestoneDao.updateMilestone(
                    existing.copy(
                        amount = newAmount,
                        status = if (existing.paidAmount >= newAmount) PaymentStatus.PAID 
                                else if (existing.paidAmount > 0) PaymentStatus.PARTIALLY_PAID 
                                else PaymentStatus.PENDING
                    )
                )
            }
        } else if (amountChange > 0) {
            paymentMilestoneDao.insertMilestone(
                PaymentMilestoneEntity(
                    clientId = clientId,
                    title = title,
                    amount = amountChange,
                    dueDate = today,
                    status = PaymentStatus.PENDING,
                    paidAmount = 0.0
                )
            )
        }
    }

    override suspend fun updateTaskScheduledDate(taskId: Int, scheduledDate: Long?) {
        taskDao.updateTaskScheduledDate(taskId, scheduledDate)
        updateWidget()
        CalendarPushWorker.syncTask(context, taskId)
    }

    override suspend fun toggleTaskSuspended(taskId: Int, isSuspended: Boolean) {
        taskDao.updateTaskSuspended(taskId, isSuspended)
    }

    override suspend fun startTimer(taskId: Int) {
        taskDao.updateStartTime(taskId, System.currentTimeMillis())
    }

    override suspend fun stopTimer(taskId: Int) {
        val taskWithClients = taskDao.getTaskById(taskId) ?: return
        val startTime = taskWithClients.task.startTime ?: return
        val delta = System.currentTimeMillis() - startTime
        taskDao.stopTimer(taskId, taskWithClients.task.accumulatedTime + delta)
    }

    override fun getUnbilledCompletedTasksForClient(clientId: Int): Flow<List<Task>> {
        return taskDao.getUnbilledCompletedTasksForClient(clientId).map { it.toDomainModelList() }
    }

    override suspend fun markTasksAsInvoicedForClient(taskIds: List<Int>, clientId: Int, invoiceId: Int) {
        taskDao.markTasksAsInvoicedForClient(taskIds, clientId, invoiceId)
    }

    override suspend fun insertTasks(tasks: List<Task>) {
        tasks.forEach { addTask(it) }
    }

    override fun getTasksForSprint(sprintId: Int): Flow<List<Task>> {
        return taskDao.getTasksForSprint(sprintId).map { it.toDomainModelList() }
    }

    override fun getTasksForInvoice(invoiceId: Int): Flow<List<Task>> {
        return taskDao.getTasksForInvoice(invoiceId).map { it.toDomainModelList() }
    }

    override fun getTasksForClient(clientId: Int): Flow<List<Task>> {
        return taskDao.getTasksForClient(clientId).map { it.toDomainModelList() }
    }

    override fun getTasksForDateRange(start: Long, end: Long): Flow<List<Task>> {
        return taskDao.getTasksForDateRange(start, end).map { it.toDomainModelList() }
    }

    override fun getCalendarTasks(start: Long, end: Long): Flow<List<Task>> {
        return taskDao.getCalendarTasks(start, end).map { it.toDomainModelList() }
    }

    override fun getUrgentTasks(): Flow<List<Task>> {
        return taskDao.getUrgentTasks().map { it.toDomainModelList() }
    }
}

// Remove these as they are now in TaskMapper.kt or redundant
/*
fun TaskEntity.toDomainModel() = ...
fun Task.toEntity() = ...
*/
