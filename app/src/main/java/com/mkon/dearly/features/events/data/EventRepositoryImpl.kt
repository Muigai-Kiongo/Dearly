package com.mkon.dearly.features.events.data

import com.mkon.dearly.core.database.dao.EventDao
import com.mkon.dearly.core.domain.mapper.toDomain
import com.mkon.dearly.core.domain.mapper.toEntity
import com.mkon.dearly.core.domain.model.Event
import com.mkon.dearly.features.events.domain.EventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class EventRepositoryImpl @Inject constructor(
    private val eventDao: EventDao
) : EventRepository {
    override suspend fun insertEvent(event: Event): Long {
        return eventDao.insertEvent(event.toEntity())
    }

    override suspend fun insertEvents(events: List<Event>) {
        eventDao.insertEvents(events.map { it.toEntity() })
    }

    override suspend fun updateEvent(event: Event) {
        eventDao.updateEvent(event.toEntity())
    }

    override suspend fun deleteEvent(event: Event) {
        eventDao.deleteEvent(event.toEntity())
    }

    override fun getAllEvents(): Flow<List<Event>> {
        return eventDao.getAllEvents().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEventsForDay(startOfDay: Long, endOfDay: Long): Flow<List<Event>> {
        return eventDao.getEventsForDay(startOfDay, endOfDay).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEventsForClient(clientId: Int): Flow<List<Event>> {
        return eventDao.getEventsForClient(clientId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getEventById(id: Int): Event? {
        return eventDao.getEventById(id)?.toDomain()
    }
}
