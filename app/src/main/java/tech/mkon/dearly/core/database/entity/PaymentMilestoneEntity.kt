package tech.mkon.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import tech.mkon.dearly.core.domain.model.PaymentStatus
import tech.mkon.dearly.core.domain.model.RepeatFrequency

@Entity(
    tableName = "payment_milestones",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["clientId"])
    ]
)
data class PaymentMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int? = null,
    val clientId: Int,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val dueDate: Long,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val title: String,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val isRecurring: Boolean = false
)
