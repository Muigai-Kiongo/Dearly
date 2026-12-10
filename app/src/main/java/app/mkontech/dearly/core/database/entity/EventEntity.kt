package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.mkontech.dearly.core.domain.model.RepeatFrequency

@Entity(
    tableName = "events",
    indices = [androidx.room.Index(value = ["googleEventId"], unique = true)]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val googleEventId: String? = null,
    val title: String,
    val description: String? = null,
    val startTime: Long,
    val endTime: Long,
    val location: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val reminderMinutesBefore: Int? = null
)
