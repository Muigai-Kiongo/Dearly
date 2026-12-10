package app.mkontech.dearly.features.events.data

import app.mkontech.dearly.core.database.dao.EventDao
import app.mkontech.dearly.core.database.entity.EventClientCrossRef
import app.mkontech.dearly.core.database.model.EventWithClients
import app.mkontech.dearly.core.domain.mapper.toDomain
import app.mkontech.dearly.core.domain.mapper.toEntity
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.widget.WidgetUpdateHelper
import app.mkontech.dearly.features.events.domain.EventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import app.mkontech.dearly.features.events.logic.CalendarPushWorker

class EventRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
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
        CalendarPushWorker.syncEvent(context, eventId.toInt())
        return eventId
    }

    override suspend fun insertEvents(events: List<Event>) {
        events.forEach { insertEvent(it) }
    }

    override suspend fun updateEvent(event: Event) {
        // Keep the Google id: the domain model doesn't carry it, and losing it
        // would make the next pull re-import this event as a duplicate.
        val googleId = eventDao.getEventById(event.id)?.googleEventId
        eventDao.updateEvent(event.toEntity().copy(googleEventId = googleId))
        // Update links (simplest way: delete all and re-insert)
        eventDao.deleteEventClientCrossRefs(event.id)
        event.clients.forEach { client ->
            eventDao.insertEventClientCrossRef(
                EventClientCrossRef(eventId = event.id, clientId = client.id)
            )
        }
        updateWidget()
        CalendarPushWorker.syncEvent(context, event.id)
    }

    override suspend fun deleteEvent(event: Event) {
        val googleId = eventDao.getEventById(event.id)?.googleEventId
        eventDao.deleteEvent(event.toEntity())
        CalendarPushWorker.removeEvent(context, event.id, googleId)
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
    clients = clients.map { it.toDomainModel() },
    isFromGoogle = event.googleEventId != null
)
