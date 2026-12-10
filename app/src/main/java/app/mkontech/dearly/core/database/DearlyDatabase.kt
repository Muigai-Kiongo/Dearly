package app.mkontech.dearly.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import app.mkontech.dearly.core.database.dao.ClientDao
import app.mkontech.dearly.core.database.dao.EventDao
import app.mkontech.dearly.core.database.dao.InvoiceDao
import app.mkontech.dearly.core.database.dao.ProjectDao
import app.mkontech.dearly.core.database.dao.TaskDao
import app.mkontech.dearly.core.database.dao.TimeLogDao
import app.mkontech.dearly.core.database.dao.SprintDao
import app.mkontech.dearly.core.database.dao.PaymentMilestoneDao
import app.mkontech.dearly.core.database.dao.ServiceDao
import app.mkontech.dearly.core.database.dao.SubscriptionDao
import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.entity.EventEntity
import app.mkontech.dearly.core.database.entity.InvoiceEntity
import app.mkontech.dearly.core.database.entity.ProjectEntity
import app.mkontech.dearly.core.database.entity.SprintEntity
import app.mkontech.dearly.core.database.entity.TaskEntity
import app.mkontech.dearly.core.database.entity.TimeLogEntity
import app.mkontech.dearly.core.database.entity.PaymentMilestoneEntity
import app.mkontech.dearly.core.database.entity.ServiceEntity
import app.mkontech.dearly.core.database.entity.SubscriptionEntity
import app.mkontech.dearly.core.database.entity.ProjectClientCrossRef
import app.mkontech.dearly.core.database.entity.EventClientCrossRef
import app.mkontech.dearly.core.database.entity.TaskClientCrossRef
import app.mkontech.dearly.core.database.entity.CalendarLinkEntity
import app.mkontech.dearly.core.database.dao.CalendarLinkDao
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ClientEntity::class,
        ProjectEntity::class,
        TaskEntity::class,
        TimeLogEntity::class,
        InvoiceEntity::class,
        EventEntity::class,
        SprintEntity::class,
        PaymentMilestoneEntity::class,
        ServiceEntity::class,
        SubscriptionEntity::class,
        ProjectClientCrossRef::class,
        EventClientCrossRef::class,
        TaskClientCrossRef::class,
        CalendarLinkEntity::class,
        app.mkontech.dearly.core.database.entity.AppNotificationEntity::class
    ],
    version = 20,
    exportSchema = false
)
abstract class DearlyDatabase : RoomDatabase() {

    abstract val clientDao: ClientDao
    abstract val projectDao: ProjectDao
    abstract val taskDao: TaskDao
    abstract val timeLogDao: TimeLogDao
    abstract val invoiceDao: InvoiceDao
    abstract val eventDao: EventDao
    abstract val sprintDao: SprintDao
    abstract val paymentMilestoneDao: PaymentMilestoneDao
    abstract val serviceDao: ServiceDao
    abstract val subscriptionDao: SubscriptionDao
    abstract val calendarLinkDao: CalendarLinkDao
    abstract val appNotificationDao: app.mkontech.dearly.core.database.dao.AppNotificationDao

    companion object {
        /** v20: in-app notification inbox. New table only. */
        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_notifications` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `body` TEXT NOT NULL, `targetId` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, `isRead` INTEGER NOT NULL, `dedupeKey` TEXT NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_app_notifications_dedupeKey` ON `app_notifications` (`dedupeKey`)")
            }
        }

        /** v19: invoice line items and notes. Additive columns only. */
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `lineItems` TEXT")
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `notes` TEXT")
            }
        }

        /** v18: Google Calendar link table. Additive, so no user data is touched. */
        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendar_links` (" +
                        "`kind` TEXT NOT NULL, `localId` INTEGER NOT NULL, " +
                        "`googleEventId` TEXT NOT NULL, `syncedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`kind`, `localId`))"
                )
            }
        }
    }
}
