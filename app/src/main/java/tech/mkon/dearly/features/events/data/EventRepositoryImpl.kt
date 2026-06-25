package tech.mkon.dearly.features.events.data

import tech.mkon.dearly.core.database.dao.EventDao
import tech.mkon.dearly.core.database.entity.EventClientCrossRef
import tech.mkon.dearly.core.database.model.EventWithClients
import tech.mkon.dearly.core.domain.mapper.toDomain
import tech.mkon.dearly.core.domain.mapper.toEntity
import tech.mkon.dearly.core.domain.mapper.toDomainModel
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.widget.WidgetUpdateHelper
import tech.mkon.dearly.features.events.domain.EventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

class EventRepositoryImpl @Inject constructor(
    private val eventDao: EventDao,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : EventRepository {

    private val scope = CoroutineScope(Dispatchers.IO)

    private fun updateWidget() {
        scope.launch {
            widgetUpdateHelper.updateWidgets()
        }
    }

    override suspend fun insertEvent(event: Event): Long {
        val eventId = eventDao.insertEvent(event.toEntity())
        
        // Link clients
        event.clients.forEach { client ->
            eventDao.insertEventClientCrossRef(
                EventClientCrossRef(eventId = eventId.toInt(), clientId = client.id)
            )
        }
        
        updateWidget()
        return eventId
    }

    override suspend fun insertEvents(events: List<Event>) {
        events.forEach { insertEvent(it) }
    }

    override suspend fun updateEvent(event: Event) {
        eventDao.updateEvent(event.toEntity())
        // Update links (simplest way: delete all and re-insert)
        eventDao.deleteEventClientCrossRefs(event.id)
        event.clients.forEach { client ->
            eventDao.insertEventClientCrossRef(
                EventClientCrossRef(eventId = event.id, clientId = client.id)
            )
        }
        updateWidget()
    }

    override suspend fun deleteEvent(event: Event) {
        eventDao.deleteEvent(event.toEntity())
        eventDao.deleteEventClientCrossRefs(event.id)
        updateWidget()
    }

    override fun getAllEvents(): Flow<List<Event>> {
        return eventDao.getAllEventsWithClients().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEventsForDateRange(start: Long, end: Long): Flow<List<Event>> {
        return eventDao.getEventsWithClientsForDateRange(start, end).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEventsForDay(startOfDay: Long, endOfDay: Long): Flow<List<Event>> {
        // Since we don't have a direct 'WithClients' query for a specific day yet,
        // let's just fetch all and filter or add it to DAO.
        // For efficiency, usually we'd add the query to DAO.
        return eventDao.getAllEventsWithClients().map { entities ->
            entities.filter { 
                it.event.startTime >= startOfDay && it.event.startTime <= endOfDay 
            }.map { it.toDomain() }
        }
    }

    override fun getEventsForClient(clientId: Int): Flow<List<Event>> {
        return eventDao.getAllEventsWithClients().map { entities ->
            entities.filter { rel -> rel.clients.any { it.id == clientId } }
                .map { it.toDomain() }
        }
    }

    override suspend fun getEventById(id: Int): Event? {
        return eventDao.getEventWithClientsById(id)?.toDomain()
    }
}

fun EventWithClients.toDomain() = Event(
    id = event.id,
    title = event.title,
    description = event.description,
    startTime = event.startTime,
    endTime = event.endTime,
    location = event.location,
    createdAt = event.createdAt,
    repeatFrequency = event.repeatFrequency,
    reminderMinutesBefore = event.reminderMinutesBefore,
    clients = clients.map { it.toDomainModel() }
)
