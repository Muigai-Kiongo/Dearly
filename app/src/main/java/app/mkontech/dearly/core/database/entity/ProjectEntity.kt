package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val totalFixedPrice: Double? = null,
    val deadline: Long? = null,
    val progressPercentage: Int = 0
)
