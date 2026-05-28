package com.mkon.dearly.features.payments.domain

import com.mkon.dearly.core.domain.model.PaymentMilestone
import com.mkon.dearly.core.domain.model.PaymentStatus
import kotlinx.coroutines.flow.Flow

interface PaymentMilestoneRepository {
    fun getAllMilestones(): Flow<List<PaymentMilestone>>
    fun getMilestonesForProject(projectId: Int): Flow<List<PaymentMilestone>>
    fun getMilestonesForClient(clientId: Int): Flow<List<PaymentMilestone>>
    suspend fun addMilestone(milestone: PaymentMilestone)
    suspend fun updateMilestoneStatus(id: Int, status: PaymentStatus)
    suspend fun updateMilestonePayment(id: Int, paidAmount: Double, status: PaymentStatus)
    suspend fun updateMilestoneDueDate(id: Int, dueDate: Long)
    suspend fun deleteMilestone(milestone: PaymentMilestone)
}
