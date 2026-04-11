package com.mkon.dearly.core.di

import com.mkon.dearly.features.clients.data.ClientRepositoryImpl
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.projects.data.ProjectRepositoryImpl
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.data.TaskRepositoryImpl
import com.mkon.dearly.features.tasks.domain.TaskRepository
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
}