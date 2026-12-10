package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import app.mkontech.dearly.core.domain.model.BillingMode
import app.mkontech.dearly.core.domain.model.TaskStatus

@Entity(
    tableName = "tasks",
    // ... foreignKeys and indices remain same
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SprintEntity::class,
            parentColumns = ["id"],
            childColumns = ["sprintId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        androidx.room.Index(value = ["projectId"]),
        androidx.room.Index(value = ["sprintId"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int? = null,
    val sprintId: Int? = null,
    val invoiceId: Int? = null,
    val title: String,
    val description: String? = null,
    val status: TaskStatus = TaskStatus.TODO,
    val isCompleted: Boolean = false,
    val scheduledDate: Long? = null,
    val isSuspended: Boolean = false,
    val isBillable: Boolean = true,
    val startTime: Long? = null,
    val accumulatedTime: Long = 0,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val billingMode: BillingMode = BillingMode.FIXED_PRICE,
    val fixedPriceAmount: Double? = null,
    val amount: Double? = null
)