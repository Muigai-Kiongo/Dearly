package app.mkontech.dearly.features.events.domain

import app.mkontech.dearly.core.domain.model.Event
import kotlinx.coroutines.flow.Flow

interface EventRepository {
    suspend fun insertEvent(event: Event): Long
    suspend fun insertEvents(events: List<Event>)
    suspend fun updateEvent(event: Event)
    suspend fun deleteEvent(event: Event)
    fun getAllEvents(): Flow<List<Event>>
    fun getEventsForDay(startOfDay: Long, endOfDay: Long): Flow<List<Event>>
    fun getEventsForDateRange(start: Long, end: Long): Flow<List<Event>>
    fun getEventsForClient(clientId: Int): Flow<List<Event>>
    suspend fun getEventById(id: Int): Event?
}