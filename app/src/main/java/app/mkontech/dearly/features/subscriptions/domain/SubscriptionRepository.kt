package app.mkontech.dearly.features.subscriptions.domain

import app.mkontech.dearly.core.domain.model.Service
import app.mkontech.dearly.core.domain.model.Subscription
import kotlinx.coroutines.flow.Flow

interface SubscriptionRepository {
    // Service methods
    fun getAllServices(): Flow<List<Service>>
    suspend fun getServiceById(id: Int): Service?
    suspend fun addService(service: Service)
    suspend fun updateService(service: Service)
    suspend fun deleteService(service: Service)

    // Subscription methods
    fun getAllSubscriptions(): Flow<List<Subscription>>
    fun getSubscriptionsForClient(clientId: Int): Flow<List<Subscription>>
    fun getActiveSubscriptions(): Flow<List<Subscription>>
    suspend fun subscribeClient(subscription: Subscription)
    suspend fun updateSubscription(subscription: Subscription)
    suspend fun cancelSubscription(id: Int)
    suspend fun updateNextBillingDate(id: Int, nextDate: Long)
}
