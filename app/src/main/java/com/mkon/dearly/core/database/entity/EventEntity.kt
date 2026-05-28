package com.mkon.dearly.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.mkon.dearly.core.domain.model.RepeatFrequency

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [androidx.room.Index(value = ["clientId"])]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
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
