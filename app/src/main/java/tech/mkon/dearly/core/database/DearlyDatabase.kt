package tech.mkon.dearly.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import tech.mkon.dearly.core.database.dao.ClientDao
import tech.mkon.dearly.core.database.dao.EventDao
import tech.mkon.dearly.core.database.dao.InvoiceDao
import tech.mkon.dearly.core.database.dao.ProjectDao
import tech.mkon.dearly.core.database.dao.TaskDao
import tech.mkon.dearly.core.database.dao.TimeLogDao
import tech.mkon.dearly.core.database.dao.SprintDao
import tech.mkon.dearly.core.database.dao.PaymentMilestoneDao
import tech.mkon.dearly.core.database.dao.ServiceDao
import tech.mkon.dearly.core.database.dao.SubscriptionDao
import tech.mkon.dearly.core.database.entity.ClientEntity
import tech.mkon.dearly.core.database.entity.EventEntity
import tech.mkon.dearly.core.database.entity.InvoiceEntity
import tech.mkon.dearly.core.database.entity.ProjectEntity
import tech.mkon.dearly.core.database.entity.SprintEntity
import tech.mkon.dearly.core.database.entity.TaskEntity
import tech.mkon.dearly.core.database.entity.TimeLogEntity
import tech.mkon.dearly.core.database.entity.PaymentMilestoneEntity
import tech.mkon.dearly.core.database.entity.ServiceEntity
import tech.mkon.dearly.core.database.entity.SubscriptionEntity
import tech.mkon.dearly.core.database.entity.ProjectClientCrossRef
import tech.mkon.dearly.core.database.entity.EventClientCrossRef
import tech.mkon.dearly.core.database.entity.TaskClientCrossRef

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
        TaskClientCrossRef::class
    ],
    version = 17,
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
}
