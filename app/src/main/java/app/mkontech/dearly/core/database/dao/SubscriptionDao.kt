package app.mkontech.dearly.core.database.dao

import androidx.room.*
import app.mkontech.dearly.core.database.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions")
    fun getAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE clientId = :clientId")
    fun getSubscriptionsForClient(clientId: Int): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE isActive = 1")
    fun getActiveSubscriptions(): Flow<List<SubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(subscription: SubscriptionEntity): Long

    @Update
    suspend fun updateSubscription(subscription: SubscriptionEntity)

    @Delete
    suspend fun deleteSubscription(subscription: SubscriptionEntity)
    
    @Query("UPDATE subscriptions SET nextBillingDate = :nextDate WHERE id = :id")
    suspend fun updateNextBillingDate(id: Int, nextDate: Long)
}
