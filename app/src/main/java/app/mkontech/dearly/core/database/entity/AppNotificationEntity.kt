package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One item in Dearly's in-app notification inbox (v20).
 * [dedupeKey] is unique, so the same reminder is never stored twice.
 */
@Entity(tableName = "app_notifications", indices = [Index(value = ["dedupeKey"], unique = true)])
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kind: String,
    val title: String,
    val body: String,
    val targetId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val dedupeKey: String
)
