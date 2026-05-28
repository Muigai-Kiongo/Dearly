package com.mkon.dearly.features.payments.data

import com.mkon.dearly.core.database.dao.PaymentMilestoneDao
import com.mkon.dearly.core.database.entity.PaymentMilestoneEntity
import com.mkon.dearly.core.domain.model.PaymentMilestone
import com.mkon.dearly.core.domain.model.PaymentStatus
import com.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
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
}

fun PaymentMilestoneEntity.toDomain() = PaymentMilestone(
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    status = status,
    title = title
)

fun PaymentMilestone.toEntity() = PaymentMilestoneEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    status = status,
    title = title
)
