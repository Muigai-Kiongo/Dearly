package tech.mkon.dearly.features.events.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.features.events.domain.EventRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import javax.inject.Inject

data class EventsUiState(
    val agendaByDay: Map<LocalDate, List<AgendaItem>> = emptyMap(),
    val expandedDays: Set<LocalDate> = emptySet(),
    val isLoading: Boolean = false
)

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _expandedDays = MutableStateFlow<Set<LocalDate>>(setOf(LocalDate.now()))
    
    // Explicitly exposing the states as requested
    val agendaByDay: StateFlow<Map<LocalDate, List<AgendaItem>>> = get7DayRangeFlows()
        .map { (tasks, events) ->
            (tasks.map { AgendaItem.TaskItem(it) } + events.map { AgendaItem.EventItem(it) })
                .sortedBy { it.timestamp }
                .groupBy { 
                    Instant.ofEpochMilli(it.timestamp)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate() 
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val expandedDays: StateFlow<Set<LocalDate>> = _expandedDays.asStateFlow()

    // Keeping uiState for compatibility if needed elsewhere, but utilizing the above for the new screen
    val uiState: StateFlow<EventsUiState> = combine(
        agendaByDay,
        expandedDays
    ) { agenda, expanded ->
        EventsUiState(
            agendaByDay = agenda,
            expandedDays = expanded,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EventsUiState(isLoading = true)
    )

    private fun get7DayRangeFlows(): Flow<Pair<List<tech.mkon.dearly.core.domain.model.Task>, List<Event>>> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        
        val end = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.DAY_OF_YEAR, 7)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis

        return combine(
            taskRepository.getTasksForDateRange(start, end),
            eventRepository.getEventsForDateRange(start, end)
        ) { tasks, events -> Pair(tasks, events) }
    }

    fun toggleDayExpansion(date: LocalDate) {
        val current = _expandedDays.value
        _expandedDays.value = if (current.contains(date)) {
            current - date
        } else {
            current + date
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            eventRepository.deleteEvent(event)
        }
    }
}
