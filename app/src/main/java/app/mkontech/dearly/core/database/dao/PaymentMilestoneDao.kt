package app.mkontech.dearly.core.database.dao

import androidx.room.*
import app.mkontech.dearly.core.database.entity.PaymentMilestoneEntity
import app.mkontech.dearly.core.domain.model.PaymentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentMilestoneDao {
    @Query("SELECT * FROM payment_milestones")
    fun getAllMilestones(): Flow<List<PaymentMilestoneEntity>>

    @Query("SELECT * FROM payment_milestones WHERE projectId = :projectId")
    fun getMilestonesForProject(projectId: Int): Flow<List<PaymentMilestoneEntity>>

    @Query("SELECT * FROM payment_milestones WHERE clientId = :clientId AND projectId = :projectId")
    fun getMilestonesForClientInProject(clientId: Int, projectId: Int): Flow<List<PaymentMilestoneEntity>>

    @Query("SELECT * FROM payment_milestones WHERE clientId = :clientId")
    fun getMilestonesForClient(clientId: Int): Flow<List<PaymentMilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: PaymentMilestoneEntity): Long

    @Update
    suspend fun updateMilestone(milestone: PaymentMilestoneEntity)

    @Delete
    suspend fun deleteMilestone(milestone: PaymentMilestoneEntity)

    @Query("UPDATE payment_milestones SET status = :status WHERE id = :id")
    suspend fun updateMilestoneStatus(id: Int, status: PaymentStatus)

    @Query("UPDATE payment_milestones SET paidAmount = :paidAmount, status = :status WHERE id = :id")
    suspend fun updateMilestonePayment(id: Int, paidAmount: Double, status: PaymentStatus)

    @Query("UPDATE payment_milestones SET dueDate = :dueDate WHERE id = :id")
    suspend fun updateMilestoneDueDate(id: Int, dueDate: Long)

    @Query("SELECT * FROM payment_milestones WHERE dueDate <= :date AND status != 'PAID'")
    fun getOverdueMilestones(date: Long): Flow<List<PaymentMilestoneEntity>>

    @Query("SELECT * FROM payment_milestones WHERE dueDate BETWEEN :start AND :end")
    fun getMilestonesInRange(start: Long, end: Long): Flow<List<PaymentMilestoneEntity>>

    @Query("SELECT * FROM payment_milestones WHERE clientId = :clientId AND projectId = :projectId AND title = :title AND dueDate = :date LIMIT 1")
    suspend fun findMilestone(clientId: Int, projectId: Int?, title: String, date: Long): PaymentMilestoneEntity?

    @Query("SELECT SUM(amount - paidAmount) FROM payment_milestones WHERE status != 'PAID'")
    fun getTotalOutstandingRevenue(): Flow<Double?>

    @Query("SELECT SUM(paidAmount) FROM payment_milestones WHERE status = 'PAID' AND dueDate >= :since")
    fun getRecentCollectedRevenue(since: Long): Flow<Double?>
}
