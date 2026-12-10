package app.mkontech.dearly.features.payments.domain

import app.mkontech.dearly.core.domain.model.PaymentMilestone
import app.mkontech.dearly.core.domain.model.PaymentStatus
import kotlinx.coroutines.flow.Flow

interface PaymentMilestoneRepository {
    fun getAllMilestones(): Flow<List<PaymentMilestone>>
    fun getMilestonesForProject(projectId: Int): Flow<List<PaymentMilestone>>
    fun getMilestonesForClientInProject(clientId: Int, projectId: Int): Flow<List<PaymentMilestone>>
    fun getMilestonesForClient(clientId: Int): Flow<List<PaymentMilestone>>
    suspend fun addMilestone(milestone: PaymentMilestone)
    suspend fun updateMilestoneStatus(id: Int, status: PaymentStatus)
    suspend fun updateMilestonePayment(id: Int, paidAmount: Double, status: PaymentStatus)
    suspend fun updateMilestoneDueDate(id: Int, dueDate: Long)
    suspend fun deleteMilestone(milestone: PaymentMilestone)
    fun getTotalOutstandingRevenue(): Flow<Double>
    fun getRecentCollectedRevenue(since: Long): Flow<Double>
}
