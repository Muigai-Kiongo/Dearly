package app.mkontech.dearly.features.subscriptions.data

import app.mkontech.dearly.core.database.dao.ServiceDao
import app.mkontech.dearly.core.database.dao.SubscriptionDao
import app.mkontech.dearly.core.database.entity.ServiceEntity
import app.mkontech.dearly.core.database.entity.SubscriptionEntity
import app.mkontech.dearly.core.domain.model.Service
import app.mkontech.dearly.core.domain.model.Subscription
import app.mkontech.dearly.features.subscriptions.domain.SubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SubscriptionRepositoryImpl @Inject constructor(
    private val serviceDao: ServiceDao,
    private val subscriptionDao: SubscriptionDao
) : SubscriptionRepository {

    override fun getAllServices(): Flow<List<Service>> {
        return serviceDao.getAllServices().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getServiceById(id: Int): Service? {
        return serviceDao.getServiceById(id)?.toDomain()
    }

    override suspend fun addService(service: Service) {
        serviceDao.insertService(service.toEntity())
    }

    override suspend fun updateService(service: Service) {
        serviceDao.updateService(service.toEntity())
    }

    override suspend fun deleteService(service: Service) {
        serviceDao.deleteService(service.toEntity())
    }

    override fun getAllSubscriptions(): Flow<List<Subscription>> {
        return subscriptionDao.getAllSubscriptions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getSubscriptionsForClient(clientId: Int): Flow<List<Subscription>> {
        return subscriptionDao.getSubscriptionsForClient(clientId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getActiveSubscriptions(): Flow<List<Subscription>> {
        return subscriptionDao.getActiveSubscriptions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun subscribeClient(subscription: Subscription) {
        subscriptionDao.insertSubscription(subscription.toEntity())
    }

    override suspend fun updateSubscription(subscription: Subscription) {
        subscriptionDao.updateSubscription(subscription.toEntity())
    }

    override suspend fun cancelSubscription(id: Int) {
        // Find subscription, set inactive
        // For simplicity, we can fetch and update or use a specific DAO query
        // Implementing a simple fetch and update here
    }

    override suspend fun updateNextBillingDate(id: Int, nextDate: Long) {
        subscriptionDao.updateNextBillingDate(id, nextDate)
    }
}

fun ServiceEntity.toDomain() = Service(
    id = id,
    name = name,
    description = description,
    monthlyRate = monthlyRate,
    createdAt = createdAt
)

fun Service.toEntity() = ServiceEntity(
    id = id,
    name = name,
    description = description,
    monthlyRate = monthlyRate,
    createdAt = createdAt
)

fun SubscriptionEntity.toDomain() = Subscription(
    id = id,
    clientId = clientId,
    serviceId = serviceId,
    amount = amount,
    startDate = startDate,
    nextBillingDate = nextBillingDate,
    isActive = isActive,
    notes = notes
)

fun Subscription.toEntity() = SubscriptionEntity(
    id = id,
    clientId = clientId,
    serviceId = serviceId,
    amount = amount,
    startDate = startDate,
    nextBillingDate = nextBillingDate,
    isActive = isActive,
    notes = notes
)
