// Path: app/src/main/java/com/mkon/dearly/core/di/DatabaseModule.kt
package app.mkontech.dearly.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import app.mkontech.dearly.core.database.DearlyDatabase
import app.mkontech.dearly.core.database.dao.ClientDao
import app.mkontech.dearly.core.database.dao.EventDao
import app.mkontech.dearly.core.database.dao.InvoiceDao
import app.mkontech.dearly.core.database.dao.PaymentMilestoneDao
import app.mkontech.dearly.core.database.dao.ProjectDao
import app.mkontech.dearly.core.database.dao.ServiceDao
import app.mkontech.dearly.core.database.dao.SprintDao
import app.mkontech.dearly.core.database.dao.SubscriptionDao
import app.mkontech.dearly.core.database.dao.TaskDao
import app.mkontech.dearly.core.database.dao.TimeLogDao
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
            .addMigrations(DearlyDatabase.MIGRATION_17_18, DearlyDatabase.MIGRATION_18_19, DearlyDatabase.MIGRATION_19_20)
            // Only used for schema jumps with no migration (pre-v17 dev builds).
            .fallbackToDestructiveMigration()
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

    @Provides
    @Singleton
    fun provideAppNotificationDao(database: DearlyDatabase): app.mkontech.dearly.core.database.dao.AppNotificationDao =
        database.appNotificationDao

    @Provides
    @Singleton
    fun provideCalendarLinkDao(database: DearlyDatabase): app.mkontech.dearly.core.database.dao.CalendarLinkDao =
        database.calendarLinkDao
}