package app.mkontech.dearly.core.domain.model

// 1. The Client Domain Model
data class Client(
    val id: Int,
    val name: String,
    val email: String? = null,
    val contactPhone: String? = null,
    val notes: String? = null,
    val pendingDues: Double? = null
)

// 2. The Project Domain Model
data class Project(
    val id: Int,
    val title: String,
    val deadline: Long? = null,
    val totalFixedPrice: Double? = null,
    val progressPercentage: Int = 0,
    val clients: List<Client> = emptyList()
)

enum class BillingMode {
    FIXED_PRICE, NON_BILLABLE
}

// 3. The Task Domain Model
data class Task(
    val id: Int,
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
    val amount: Double? = null,
    val clients: List<Client> = emptyList()
)

// 4. Time Log Model
data class TimeLog(
    val id: Int = 0,
    val taskId: Int,
    val startTime: Long,
    val endTime: Long? = null,
    val durationInSeconds: Long = 0,
    val note: String? = null
)

// 5. Invoice Model
data class Invoice(
    val id: Int = 0,
    val clientId: Int,
    val amount: Double,
    val status: InvoiceStatus,
    val issuedDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val googleDriveLink: String? = null,
    /** What's billed. Empty on invoices made before line items existed; those fall back to their tasks. */
    val items: List<InvoiceLine> = emptyList(),
    val notes: String? = null
)

/** One billed line. [taskId] links it to the task it came from, if any. */
@kotlinx.serialization.Serializable
data class InvoiceLine(
    val description: String,
    val details: String? = null,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val taskId: Int? = null
) {
    val total: Double get() = quantity * unitPrice
}

enum class InvoiceStatus {
    DRAFT, SENT, PAID, OVERDUE
}

enum class PaymentStatus {
    PENDING, PARTIALLY_PAID, PAID, OVERDUE
}

data class PaymentMilestone(
    val id: Int = 0,
    val projectId: Int? = null,
    val clientId: Int,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val dueDate: Long,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val title: String,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val isRecurring: Boolean = false
) {
    val balance: Double get() = amount - paidAmount
}

enum class TaskStatus {
    BACKLOG, TODO, IN_PROGRESS, REVIEW, DONE
}

enum class RepeatFrequency {
    NONE, DAILY, WEEKLY, MONTHLY
}

// 6. Event Domain Model
data class Event(
    val id: Int = 0,
    val title: String,
    val description: String? = null,
    val startTime: Long,
    val endTime: Long,
    val location: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val reminderMinutesBefore: Int? = null,
    val clients: List<Client> = emptyList(),
    /** Came from Google Calendar (vs. created in Dearly). */
    val isFromGoogle: Boolean = false
)

// 7. Sprint Domain Model
data class Sprint(
    val id: Int = 0,
    val clientId: Int? = null,
    val name: String,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean = false
)

// 8. Service Model (The offering)
data class Service(
    val id: Int = 0,
    val name: String,
    val description: String? = null,
    val monthlyRate: Double,
    val createdAt: Long = System.currentTimeMillis()
)

// 9. Subscription Model (The active link)
data class Subscription(
    val id: Int = 0,
    val clientId: Int,
    val serviceId: Int,
    val amount: Double,
    val startDate: Long,
    val nextBillingDate: Long,
    val isActive: Boolean = true,
    val notes: String? = null
)
