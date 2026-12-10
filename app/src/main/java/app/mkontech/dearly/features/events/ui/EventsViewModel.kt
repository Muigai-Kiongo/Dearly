package app.mkontech.dearly.features.events.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.features.events.domain.EventRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** Google-Calendar-style views. */
enum class CalendarMode(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month") }

data class CalendarUiState(
    val mode: CalendarMode = CalendarMode.WEEK,
    val selected: LocalDate = LocalDate.now(),
    /** Every day in the visible range (empty days included), items sorted by time. */
    val days: Map<LocalDate, List<AgendaItem>> = emptyMap(),
    val filter: AgendaFilter = AgendaFilter.ALL
) {
    val itemsForSelected: List<AgendaItem> get() = days[selected].orEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EventsViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val mode = MutableStateFlow(CalendarMode.WEEK)
    private val selected = MutableStateFlow(LocalDate.now())
    private val filter = MutableStateFlow(AgendaFilter.ALL)

    /** First and last day shown for a mode around a date. */
    private fun range(mode: CalendarMode, day: LocalDate): Pair<LocalDate, LocalDate> = when (mode) {
        CalendarMode.DAY -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) to
            day.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)) // week strip needs dots for the week
        CalendarMode.WEEK -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) to
            day.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        CalendarMode.MONTH -> day.withDayOfMonth(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) to
            day.with(TemporalAdjusters.lastDayOfMonth()).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    }

    private val visibleRange = combine(mode, selected) { m, d -> range(m, d) }.distinctUntilChanged()

    private val days: Flow<Map<LocalDate, List<AgendaItem>>> = visibleRange.flatMapLatest { (first, last) ->
        val zone = ZoneId.systemDefault()
        // A day of margin each side so UTC-midnight task dates are still caught.
        val start = first.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = last.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        combine(
            taskRepository.getCalendarTasks(start, end),
            eventRepository.getEventsForDateRange(start, end),
            filter
        ) { tasks, events, f ->
            val items = buildList {
                if (f != AgendaFilter.EVENTS) addAll(tasks.map { AgendaItem.TaskItem(it) })
                if (f != AgendaFilter.TASKS) addAll(events.map { AgendaItem.EventItem(it) })
            }.groupBy { it.day }
            generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.associateWith { day ->
                items[day].orEmpty().sortedWith(
                    compareBy<AgendaItem> { if (it is AgendaItem.TaskItem) 0 else 1 }.thenBy { it.timestamp }
                )
            }
        }
    }

    val state: StateFlow<CalendarUiState> = combine(mode, selected, days, filter) { m, s, d, f ->
        CalendarUiState(m, s, d, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun setMode(m: CalendarMode) { mode.value = m }
    fun select(day: LocalDate) { selected.value = day }
    fun goToday() { selected.value = LocalDate.now() }
    fun setFilter(f: AgendaFilter) { filter.value = f }

    /** Previous / next day, week or month depending on the view. */
    fun step(forward: Boolean) {
        val n = if (forward) 1L else -1L
        selected.update {
            when (mode.value) {
                CalendarMode.DAY -> it.plusDays(n)
                CalendarMode.WEEK -> it.plusWeeks(n)
                CalendarMode.MONTH -> it.plusMonths(n)
            }
        }
    }

    fun toggleTaskDone(item: AgendaItem.TaskItem) {
        viewModelScope.launch {
            taskRepository.updateTaskStatus(item.task.id, if (item.isDone) TaskStatus.TODO else TaskStatus.DONE)
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch { eventRepository.deleteEvent(event) }
    }
}
