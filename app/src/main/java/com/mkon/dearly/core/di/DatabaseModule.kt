// Path: app/src/main/java/com/mkon/dearly/core/di/DatabaseModule.kt
package com.mkon.dearly.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import com.mkon.dearly.core.database.DearlyDatabase
import com.mkon.dearly.core.database.dao.ClientDao
import com.mkon.dearly.core.database.dao.ProjectDao
import com.mkon.dearly.core.database.dao.TaskDao
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class) // This ensures the database lives as long as the app does
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDearlyDatabase(@ApplicationContext context: Context): DearlyDatabase {
        return Room.databaseBuilder(
            context,
            DearlyDatabase::class.java,
            "dearly_database"
        )
            .fallbackToDestructiveMigration() // Wipes DB if you change the schema (fine for early dev)
            .build()
    }

    @Provides
    @Singleton
    fun provideClientDao(database: DearlyDatabase): ClientDao = database.clientDao

    @Provides
    @Singleton
    fun provideProjectDao(database: DearlyDatabase): ProjectDao = database.projectDao

    @Provides
    @Singleton
    fun provideTaskDao(database: DearlyDatabase): TaskDao = database.taskDao
}