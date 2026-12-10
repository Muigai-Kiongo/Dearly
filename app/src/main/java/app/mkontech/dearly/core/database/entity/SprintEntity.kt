package app.mkontech.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sprints",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["clientId"])]
)
data class SprintEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int? = null,
    val name: String,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean = false
)