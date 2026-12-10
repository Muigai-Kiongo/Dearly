package app.mkontech.dearly.core.di

import app.mkontech.dearly.features.clients.data.ClientRepositoryImpl
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.events.data.EventRepositoryImpl
import app.mkontech.dearly.features.events.domain.EventRepository
import app.mkontech.dearly.features.invoicing.data.InvoiceRepositoryImpl
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.payments.data.PaymentMilestoneRepositoryImpl
import app.mkontech.dearly.features.payments.domain.PaymentMilestoneRepository
import app.mkontech.dearly.features.projects.data.ProjectRepositoryImpl
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.sprints.data.SprintRepositoryImpl
import app.mkontech.dearly.features.sprints.domain.SprintRepository
import app.mkontech.dearly.features.subscriptions.data.SubscriptionRepositoryImpl
import app.mkontech.dearly.features.subscriptions.domain.SubscriptionRepository
import app.mkontech.dearly.features.tasks.data.TaskRepositoryImpl
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.features.time_tracking.data.TimeRepositoryImpl
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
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