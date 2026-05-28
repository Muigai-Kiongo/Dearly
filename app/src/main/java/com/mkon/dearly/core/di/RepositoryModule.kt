package com.mkon.dearly.core.di

import com.mkon.dearly.features.clients.data.ClientRepositoryImpl
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.events.data.EventRepositoryImpl
import com.mkon.dearly.features.events.domain.EventRepository
import com.mkon.dearly.features.invoicing.data.InvoiceRepositoryImpl
import com.mkon.dearly.features.invoicing.domain.InvoiceRepository
import com.mkon.dearly.features.payments.data.PaymentMilestoneRepositoryImpl
import com.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import com.mkon.dearly.features.projects.data.ProjectRepositoryImpl
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.sprints.data.SprintRepositoryImpl
import com.mkon.dearly.features.sprints.domain.SprintRepository
import com.mkon.dearly.features.tasks.data.TaskRepositoryImpl
import com.mkon.dearly.features.tasks.domain.TaskRepository
import com.mkon.dearly.features.time_tracking.data.TimeRepositoryImpl
import com.mkon.dearly.features.time_tracking.domain.TimeRepository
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
}