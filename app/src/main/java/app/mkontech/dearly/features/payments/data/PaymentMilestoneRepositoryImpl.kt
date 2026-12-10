package app.mkontech.dearly.features.payments.data

import app.mkontech.dearly.core.database.dao.PaymentMilestoneDao
import app.mkontech.dearly.core.database.entity.PaymentMilestoneEntity
import app.mkontech.dearly.core.domain.model.PaymentMilestone
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.features.payments.domain.PaymentMilestoneRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PaymentMilestoneRepositoryImpl @Inject constructor(
    private val paymentMilestoneDao: PaymentMilestoneDao
) : PaymentMilestoneRepository {

    override fun getAllMilestones(): Flow<List<PaymentMilestone>> {
        return paymentMilestoneDao.getAllMilestones().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getMilestonesForProject(projectId: Int): Flow<List<PaymentMilestone>> {
        return paymentMilestoneDao.getMilestonesForProject(projectId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getMilestonesForClient(clientId: Int): Flow<List<PaymentMilestone>> {
        return paymentMilestoneDao.getMilestonesForClient(clientId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getMilestonesForClientInProject(clientId: Int, projectId: Int): Flow<List<PaymentMilestone>> {
        return paymentMilestoneDao.getMilestonesForClientInProject(clientId, projectId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addMilestone(milestone: PaymentMilestone) {
        paymentMilestoneDao.insertMilestone(milestone.toEntity())
    }

    override suspend fun updateMilestoneStatus(id: Int, status: PaymentStatus) {
        paymentMilestoneDao.updateMilestoneStatus(id, status)
    }

    override suspend fun updateMilestonePayment(id: Int, paidAmount: Double, status: PaymentStatus) {
        paymentMilestoneDao.updateMilestonePayment(id, paidAmount, status)
    }

    override suspend fun updateMilestoneDueDate(id: Int, dueDate: Long) {
        paymentMilestoneDao.updateMilestoneDueDate(id, dueDate)
    }

    override suspend fun deleteMilestone(milestone: PaymentMilestone) {
        paymentMilestoneDao.deleteMilestone(milestone.toEntity())
    }

    override fun getTotalOutstandingRevenue(): Flow<Double> {
        return paymentMilestoneDao.getTotalOutstandingRevenue().map { it ?: 0.0 }
    }

    override fun getRecentCollectedRevenue(since: Long): Flow<Double> {
        return paymentMilestoneDao.getRecentCollectedRevenue(since).map { it ?: 0.0 }
    }
}

fun PaymentMilestoneEntity.toDomain() = PaymentMilestone(
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    status = status,
    title = title,
    repeatFrequency = repeatFrequency,
    isRecurring = isRecurring
)

fun PaymentMilestone.toEntity() = PaymentMilestoneEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    status = status,
    title = title,
    repeatFrequency = repeatFrequency,
    isRecurring = isRecurring
)
