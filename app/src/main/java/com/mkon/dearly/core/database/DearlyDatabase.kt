package com.mkon.dearly.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mkon.dearly.core.database.dao.ClientDao
import com.mkon.dearly.core.database.dao.EventDao
import com.mkon.dearly.core.database.dao.InvoiceDao
import com.mkon.dearly.core.database.dao.ProjectDao
import com.mkon.dearly.core.database.dao.TaskDao
import com.mkon.dearly.core.database.dao.TimeLogDao
import com.mkon.dearly.core.database.dao.SprintDao
import com.mkon.dearly.core.database.dao.PaymentMilestoneDao
import com.mkon.dearly.core.database.entity.ClientEntity
import com.mkon.dearly.core.database.entity.EventEntity
import com.mkon.dearly.core.database.entity.InvoiceEntity
import com.mkon.dearly.core.database.entity.ProjectEntity
import com.mkon.dearly.core.database.entity.SprintEntity
import com.mkon.dearly.core.database.entity.TaskEntity
import com.mkon.dearly.core.database.entity.TimeLogEntity
import com.mkon.dearly.core.database.entity.PaymentMilestoneEntity

@Database(
    entities = [
        ClientEntity::class,
        ProjectEntity::class,
        TaskEntity::class,
        TimeLogEntity::class,
        InvoiceEntity::class,
        EventEntity::class,
        SprintEntity::class,
        PaymentMilestoneEntity::class
    ],
    version = 11,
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
}
