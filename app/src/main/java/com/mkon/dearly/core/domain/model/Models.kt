package com.mkon.dearly.core.domain.model

// 1. The Client Domain Model
data class Client(
    val id: Int,
    val name: String,
    val email: String? = null,
    val contactPhone: String? = null,
    val notes: String? = null
)

// 2. The Project Domain Model
data class Project(
    val id: Int,
    val clientId: Int,
    val title: String,
    val deadline: Long? = null
)

enum class BillingMode {
    FIXED_PRICE, NON_BILLABLE
}

// 3. The Task Domain Model
data class Task(
    val id: Int,
    val projectId: Int? = null,
    val clientId: Int? = null,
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
    val fixedPriceAmount: Double? = null
)

// 4. Time Log Model
data class TimeLog(
    val id: Int = 0,
    val taskId: Int,
    val startTime: Long,
    val endTime: Long? = null,
    val durationMillis: Long = 0
)

// 5. Invoice Model
data class Invoice(
    val id: Int = 0,
    val clientId: Int,
    val amount: Double,
    val status: InvoiceStatus,
    val issuedDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null
)

enum class InvoiceStatus {
    DRAFT, SENT, PAID, OVERDUE
}

enum class PaymentStatus {
    PENDING, PARTIALLY_PAID, PAID, OVERDUE
}

data class PaymentMilestone(
    val id: Int = 0,
    val projectId: Int? = null,
    val clientId: Int? = null,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val dueDate: Long,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val title: String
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
    val clientId: Int? = null,
    val title: String,
    val description: String? = null,
    val startTime: Long,
    val endTime: Long,
    val location: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val reminderMinutesBefore: Int? = null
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
