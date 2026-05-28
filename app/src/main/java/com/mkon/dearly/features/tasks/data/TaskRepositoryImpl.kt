package com.mkon.dearly.features.tasks.data

import com.mkon.dearly.core.database.dao.PaymentMilestoneDao
import com.mkon.dearly.core.database.dao.TaskDao
import com.mkon.dearly.core.database.entity.PaymentMilestoneEntity
import com.mkon.dearly.core.database.entity.TaskEntity
import com.mkon.dearly.core.domain.model.PaymentStatus
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.domain.model.TaskStatus
import com.mkon.dearly.features.tasks.domain.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject

class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val paymentMilestoneDao: PaymentMilestoneDao
) : TaskRepository {

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getTaskById(taskId: Int): Task? {
        return taskDao.getTaskById(taskId)?.toDomainModel()
    }

    override suspend fun addTask(task: Task): Long {
        return taskDao.insertTask(task.toEntity())
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
    }

    override suspend fun updateTaskStatus(taskId: Int, status: TaskStatus) {
        val task = taskDao.getTaskById(taskId) ?: return
        val oldStatus = task.status
        
        taskDao.updateTaskStatus(taskId, status)

        // Automatic Billing Logic
        if (task.isBillable && task.fixedPriceAmount != null && task.clientId != null) {
            val amount = task.fixedPriceAmount!!
            
            if (oldStatus != TaskStatus.DONE && status == TaskStatus.DONE) {
                // Task marked as DONE -> Add to milestone
                updateAutomaticMilestone(task.clientId, amount)
            } else if (oldStatus == TaskStatus.DONE && status != TaskStatus.DONE) {
                // Task moved back from DONE -> Subtract from milestone
                updateAutomaticMilestone(task.clientId, -amount)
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
        val existing = paymentMilestoneDao.findMilestone(clientId, title, today)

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
    }

    override suspend fun toggleTaskSuspended(taskId: Int, isSuspended: Boolean) {
        taskDao.updateTaskSuspended(taskId, isSuspended)
    }

    override suspend fun startTimer(taskId: Int) {
        taskDao.updateStartTime(taskId, System.currentTimeMillis())
    }

    override suspend fun stopTimer(taskId: Int) {
        val task = taskDao.getTaskById(taskId) ?: return
        val startTime = task.startTime ?: return
        val delta = System.currentTimeMillis() - startTime
        taskDao.stopTimer(taskId, task.accumulatedTime + delta)
    }

    override fun getUnbilledCompletedTasksForClient(clientId: Int): Flow<List<Task>> {
        return taskDao.getUnbilledCompletedTasksForClient(clientId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun markTasksAsInvoiced(taskIds: List<Int>, invoiceId: Int) {
        taskDao.markTasksAsInvoiced(taskIds, invoiceId)
    }

    override suspend fun insertTasks(tasks: List<Task>) {
        taskDao.insertTasks(tasks.map { it.toEntity() })
    }

    override fun getTasksForSprint(sprintId: Int): Flow<List<Task>> {
        return taskDao.getTasksForSprint(sprintId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getTasksForDailyAgenda(date: Long): Flow<List<Task>> {
        return taskDao.getTasksForDailyAgenda(date).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getTasksForClient(clientId: Int): Flow<List<Task>> {
        return taskDao.getTasksForClient(clientId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }
}

fun TaskEntity.toDomainModel() = Task(
    id = id,
    projectId = projectId,
    clientId = clientId,
    sprintId = sprintId,
    invoiceId = invoiceId,
    title = title,
    description = description,
    status = status,
    isCompleted = isCompleted,
    scheduledDate = scheduledDate,
    isSuspended = isSuspended,
    isBillable = isBillable,
    startTime = startTime,
    accumulatedTime = accumulatedTime,
    deadline = deadline,
    createdAt = createdAt,
    billingMode = billingMode,
    fixedPriceAmount = fixedPriceAmount
)

fun Task.toEntity() = TaskEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    sprintId = sprintId,
    invoiceId = invoiceId,
    title = title,
    description = description,
    status = status,
    isCompleted = isCompleted,
    scheduledDate = scheduledDate,
    isSuspended = isSuspended,
    isBillable = isBillable,
    startTime = startTime,
    accumulatedTime = accumulatedTime,
    deadline = deadline,
    createdAt = createdAt,
    billingMode = billingMode,
    fixedPriceAmount = fixedPriceAmount
)
