// Path: app/src/main/java/com/mkon/dearly/core/di/DatabaseModule.kt
package tech.mkon.dearly.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import tech.mkon.dearly.core.database.DearlyDatabase
import tech.mkon.dearly.core.database.dao.ClientDao
import tech.mkon.dearly.core.database.dao.EventDao
import tech.mkon.dearly.core.database.dao.InvoiceDao
import tech.mkon.dearly.core.database.dao.PaymentMilestoneDao
import tech.mkon.dearly.core.database.dao.ProjectDao
import tech.mkon.dearly.core.database.dao.ServiceDao
import tech.mkon.dearly.core.database.dao.SprintDao
import tech.mkon.dearly.core.database.dao.SubscriptionDao
import tech.mkon.dearly.core.database.dao.TaskDao
import tech.mkon.dearly.core.database.dao.TimeLogDao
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

    @Provides
    @Singleton
    fun provideTimeLogDao(database: DearlyDatabase): TimeLogDao = database.timeLogDao

    @Provides
    @Singleton
    fun provideInvoiceDao(database: DearlyDatabase): InvoiceDao = database.invoiceDao

    @Provides
    @Singleton
    fun provideEventDao(database: DearlyDatabase): EventDao = database.eventDao

    @Provides
    @Singleton
    fun provideSprintDao(database: DearlyDatabase): SprintDao = database.sprintDao

    @Provides
    @Singleton
    fun providePaymentMilestoneDao(database: DearlyDatabase): PaymentMilestoneDao = database.paymentMilestoneDao

    @Provides
    @Singleton
    fun provideServiceDao(database: DearlyDatabase): ServiceDao = database.serviceDao

    @Provides
    @Singleton
    fun provideSubscriptionDao(database: DearlyDatabase): SubscriptionDao = database.subscriptionDao
}