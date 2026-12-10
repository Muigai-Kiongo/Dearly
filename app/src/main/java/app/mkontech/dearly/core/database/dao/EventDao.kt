package app.mkontech.dearly.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.mkontech.dearly.core.database.entity.EventEntity
import app.mkontech.dearly.core.database.entity.EventClientCrossRef
import app.mkontech.dearly.core.database.model.EventWithClients
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<EventEntity>)

    @Query("SELECT id FROM events WHERE googleEventId = :googleEventId")
    suspend fun getEventIdByGoogleId(googleEventId: String): Int?

    @Transaction
    suspend fun upsertSyncEvents(events: List<EventEntity>) {
        events.forEach { event ->
            val existingId = event.googleEventId?.let { getEventIdByGoogleId(it) }
            if (existingId != null) {
                updateEvent(event.copy(id = existingId))
            } else {
                insertEvent(event)
            }
        }
    }

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Query("SELECT * FROM events WHERE googleEventId = :googleEventId")
    suspend fun getEventByGoogleId(googleEventId: String): EventEntity?

    /** Google-sourced events inside a window, used to drop ones deleted in Google. */
    @Query("SELECT * FROM events WHERE googleEventId IS NOT NULL AND startTime BETWEEN :start AND :end")
    suspend fun getGoogleEventsInRange(start: Long, end: Long): List<EventEntity>

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventClientCrossRefs(crossRefs: List<EventClientCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventClientCrossRef(crossRef: EventClientCrossRef)

    @Query("DELETE FROM event_client_cross_ref WHERE eventId = :eventId")
    suspend fun deleteEventClientCrossRefs(eventId: Int)

    @Transaction
    @Query("SELECT * FROM events WHERE startTime >= :start AND startTime <= :end ORDER BY startTime ASC")
    fun getEventsWithClientsForDateRange(start: Long, end: Long): Flow<List<EventWithClients>>

    @Transaction
    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun getAllEventsWithClients(): Flow<List<EventWithClients>>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventWithClientsById(id: Int): EventWithClients?

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: Int): EventEntity?

    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun getAllEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE startTime >= :startOfDay AND startTime <= :endOfDay ORDER BY startTime ASC")
    fun getEventsForDay(startOfDay: Long, endOfDay: Long): Flow<List<EventEntity>>
}
