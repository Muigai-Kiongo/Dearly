package tech.mkon.dearly.features.events.ui

import androidx.navigation.toRoute
import tech.mkon.dearly.core.navigation.AddEditEventRoute
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.RepeatFrequency
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.events.domain.EventRepository
import tech.mkon.dearly.features.events.logic.EventAlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class AddEditEventState(
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val selectedClients: List<Client> = emptyList(),
    val clients: List<Client> = emptyList(),
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long = System.currentTimeMillis() + 3600000, // +1 hour
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val reminderMinutesBefore: Int? = null,
    val isClientDropdownExpanded: Boolean = false,
    val isRepeatDropdownExpanded: Boolean = false,
    val isReminderDropdownExpanded: Boolean = false,
    val isSaved: Boolean = false
)

sealed interface AddEditEventEvent {
    data class OnTitleChange(val title: String) : AddEditEventEvent
    data class OnDescriptionChange(val description: String) : AddEditEventEvent
    data class OnLocationChange(val location: String) : AddEditEventEvent
    data class OnToggleClient(val client: Client) : AddEditEventEvent
    data class OnClientDropdownExpandedChange(val expanded: Boolean) : AddEditEventEvent
    data class OnRepeatFrequencySelected(val frequency: RepeatFrequency) : AddEditEventEvent
    data class OnRepeatDropdownExpandedChange(val expanded: Boolean) : AddEditEventEvent
    data class OnReminderMinutesSelected(val minutes: Int?) : AddEditEventEvent
    data class OnReminderDropdownExpandedChange(val expanded: Boolean) : AddEditEventEvent
    data class OnStartTimeChange(val time: Long) : AddEditEventEvent
    data class OnEndTimeChange(val time: Long) : AddEditEventEvent
    object OnSaveClick : AddEditEventEvent
}

@HiltViewModel
class AddEditEventViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val clientRepository: ClientRepository,
    private val eventAlarmScheduler: EventAlarmScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<AddEditEventRoute>()
    private val eventId = navArgs.eventId

    private val _state = MutableStateFlow(AddEditEventState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            clientRepository.getAllClients().collect { clients ->
                _state.update { it.copy(clients = clients) }
            }
        }
        
        eventId?.let { id ->
            viewModelScope.launch {
                eventRepository.getEventById(id)?.let { event ->
                    _state.update { 
                        it.copy(
                            title = event.title,
                            description = event.description ?: "",
                            location = event.location ?: "",
                            startTime = event.startTime,
                            endTime = event.endTime,
                            repeatFrequency = event.repeatFrequency,
                            reminderMinutesBefore = event.reminderMinutesBefore,
                            selectedClients = event.clients
                        )
                    }
                }
            }
        }
    }

    fun onEvent(event: AddEditEventEvent) {
        when (event) {
            is AddEditEventEvent.OnTitleChange -> {
                _state.update { it.copy(title = event.title) }
            }
            is AddEditEventEvent.OnDescriptionChange -> {
                _state.update { it.copy(description = event.description) }
            }
            is AddEditEventEvent.OnLocationChange -> {
                _state.update { it.copy(location = event.location) }
            }
            is AddEditEventEvent.OnToggleClient -> {
                _state.update { state ->
                    val newSelectedClients = if (state.selectedClients.contains(event.client)) {
                        state.selectedClients - event.client
                    } else {
                        state.selectedClients + event.client
                    }
                    state.copy(selectedClients = newSelectedClients)
                }
            }
            is AddEditEventEvent.OnClientDropdownExpandedChange -> {
                _state.update { it.copy(isClientDropdownExpanded = event.expanded) }
            }
            is AddEditEventEvent.OnRepeatFrequencySelected -> {
                _state.update { it.copy(repeatFrequency = event.frequency) }
            }
            is AddEditEventEvent.OnRepeatDropdownExpandedChange -> {
                _state.update { it.copy(isRepeatDropdownExpanded = event.expanded) }
            }
            is AddEditEventEvent.OnReminderMinutesSelected -> {
                _state.update { it.copy(reminderMinutesBefore = event.minutes) }
            }
            is AddEditEventEvent.OnReminderDropdownExpandedChange -> {
                _state.update { it.copy(isReminderDropdownExpanded = event.expanded) }
            }
            is AddEditEventEvent.OnStartTimeChange -> {
                _state.update { it.copy(startTime = event.time) }
            }
            is AddEditEventEvent.OnEndTimeChange -> {
                _state.update { it.copy(endTime = event.time) }
            }
            AddEditEventEvent.OnSaveClick -> {
                saveEvent()
            }
        }
    }

    private fun saveEvent() {
        val currentState = _state.value
        if (currentState.title.isBlank()) return

        viewModelScope.launch {
            val event = Event(
                id = eventId ?: 0,
                title = currentState.title,
                description = currentState.description.ifBlank { null },
                location = currentState.location.ifBlank { null },
                startTime = currentState.startTime,
                endTime = currentState.endTime,
                repeatFrequency = currentState.repeatFrequency,
                reminderMinutesBefore = currentState.reminderMinutesBefore,
                clients = currentState.selectedClients
            )
            val id = if (eventId == null) {
                eventRepository.insertEvent(event)
            } else {
                eventRepository.updateEvent(event)
                eventId.toLong()
            }
            
            if (event.reminderMinutesBefore != null) {
                eventAlarmScheduler.schedule(event.copy(id = id.toInt()))
            } else {
                eventAlarmScheduler.cancel(event.copy(id = id.toInt()))
            }
            _state.update { it.copy(isSaved = true) }
        }
    }
}
