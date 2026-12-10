package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String? = null,
    val monthlyRate: Double,
    val createdAt: Long = System.currentTimeMillis()
)
