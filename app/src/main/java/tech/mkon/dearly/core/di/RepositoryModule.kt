package tech.mkon.dearly.core.di

import tech.mkon.dearly.features.clients.data.ClientRepositoryImpl
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.events.data.EventRepositoryImpl
import tech.mkon.dearly.features.events.domain.EventRepository
import tech.mkon.dearly.features.invoicing.data.InvoiceRepositoryImpl
import tech.mkon.dearly.features.invoicing.domain.InvoiceRepository
import tech.mkon.dearly.features.payments.data.PaymentMilestoneRepositoryImpl
import tech.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import tech.mkon.dearly.features.projects.data.ProjectRepositoryImpl
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import tech.mkon.dearly.features.sprints.data.SprintRepositoryImpl
import tech.mkon.dearly.features.sprints.domain.SprintRepository
import tech.mkon.dearly.features.subscriptions.data.SubscriptionRepositoryImpl
import tech.mkon.dearly.features.subscriptions.domain.SubscriptionRepository
import tech.mkon.dearly.features.tasks.data.TaskRepositoryImpl
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import tech.mkon.dearly.features.time_tracking.data.TimeRepositoryImpl
import tech.mkon.dearly.features.time_tracking.domain.TimeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindClientRepository(impl: ClientRepositoryImpl): ClientRepository

    @Binds
    @Singleton
    abstract fun bindProjectRepository(impl: ProjectRepositoryImpl): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindTimeRepository(impl: TimeRepositoryImpl): TimeRepository

    @Binds
    @Singleton
    abstract fun bindInvoiceRepository(impl: InvoiceRepositoryImpl): InvoiceRepository

    @Binds
    @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds
    @Singleton
    abstract fun bindSprintRepository(impl: SprintRepositoryImpl): SprintRepository

    @Binds
    @Singleton
    abstract fun bindPaymentMilestoneRepository(impl: PaymentMilestoneRepositoryImpl): PaymentMilestoneRepository

    @Binds
    @Singleton
    abstract fun bindSubscriptionRepository(impl: SubscriptionRepositoryImpl): SubscriptionRepository
}