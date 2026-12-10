package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class InvoiceStatus {
    DRAFT, SENT, PAID, OVERDUE
}

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["clientId"])]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int,
    val amount: Double,
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val issuedDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val googleDriveLink: String? = null,
    /** JSON list of InvoiceLine (added in v19). */
    val lineItems: String? = null,
    val notes: String? = null
)
