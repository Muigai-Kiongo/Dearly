package com.mkon.dearly.features.events.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Event
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.events.domain.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class EventItemUiState(
    val event: Event,
    val client: Client?
)

data class EventsUiState(
    val groupedEvents: Map<String, List<EventItemUiState>> = emptyMap(),
    val isLoading: Boolean = false
)

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventsUiState(isLoading = true))
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    init {
        loadEvents()
    }

    private fun loadEvents() {
        viewModelScope.launch {
            combine(
                eventRepository.getAllEvents(),
                clientRepository.getAllClients()
            ) { events, clients ->
                val clientMap = clients.associateBy { it.id }
                val eventItemUiStates = events.map { event ->
                    EventItemUiState(
                        event = event,
                        client = clientMap[event.clientId]
                    )
                }
                groupEventsByDay(eventItemUiStates)
            }.collect { grouped ->
                _uiState.value = EventsUiState(groupedEvents = grouped, isLoading = false)
            }
        }
    }

    private fun groupEventsByDay(events: List<EventItemUiState>): Map<String, List<EventItemUiState>> {
        val today = Calendar.getInstance()
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

        val dateFormatter = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())

        return events.groupBy { eventItem ->
            val eventDate = Calendar.getInstance().apply { timeInMillis = eventItem.event.startTime }
            
            when {
                isSameDay(eventDate, today) -> "Today"
                isSameDay(eventDate, tomorrow) -> "Tomorrow"
                else -> dateFormatter.format(Date(eventItem.event.startTime))
            }
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            eventRepository.deleteEvent(event)
        }
    }
}
