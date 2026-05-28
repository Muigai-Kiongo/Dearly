package com.mkon.dearly.features.clients.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Event
import com.mkon.dearly.core.domain.model.PaymentMilestone
import com.mkon.dearly.core.domain.model.PaymentStatus
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.navigation.ClientDetailRoute
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.events.domain.EventRepository
import com.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClientProfileState(
    val client: Client? = null,
    val projects: List<Project> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val events: List<Event> = emptyList(),
    val paymentMilestones: List<PaymentMilestone> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ClientDetailViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val paymentRepository: PaymentMilestoneRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<ClientDetailRoute>()
    private val clientId = navArgs.clientId

    val state: StateFlow<ClientProfileState> = combine(
        flow { emit(clientRepository.getClientById(clientId)) },
        projectRepository.getProjectsForClient(clientId),
        taskRepository.getTasksForClient(clientId),
        eventRepository.getEventsForClient(clientId),
        paymentRepository.getMilestonesForClient(clientId)
    ) { client, projects, tasks, events, payments ->
        ClientProfileState(
            client = client,
            projects = projects,
            tasks = tasks,
            events = events,
            paymentMilestones = payments,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClientProfileState()
    )

    fun onUpdatePaymentAmount(milestone: PaymentMilestone, newPaidAmount: Double) {
        viewModelScope.launch {
            val status = when {
                newPaidAmount >= milestone.amount -> PaymentStatus.PAID
                newPaidAmount > 0 -> PaymentStatus.PARTIALLY_PAID
                else -> if (milestone.dueDate < System.currentTimeMillis()) PaymentStatus.OVERDUE else PaymentStatus.PENDING
            }
            paymentRepository.updateMilestonePayment(milestone.id, newPaidAmount, status)
        }
    }

    fun onUpdateDueDate(milestone: PaymentMilestone, newDueDate: Long) {
        viewModelScope.launch {
            paymentRepository.updateMilestoneDueDate(milestone.id, newDueDate)
            
            // Also refresh status if it was pending/overdue
            if (milestone.status != PaymentStatus.PAID && milestone.status != PaymentStatus.PARTIALLY_PAID) {
                val newStatus = if (newDueDate < System.currentTimeMillis()) PaymentStatus.OVERDUE else PaymentStatus.PENDING
                paymentRepository.updateMilestoneStatus(milestone.id, newStatus)
            }
        }
    }

    fun onTogglePaymentStatus(milestone: PaymentMilestone) {
        viewModelScope.launch {
            val newStatus = if (milestone.status == PaymentStatus.PAID) {
                if (milestone.dueDate < System.currentTimeMillis()) PaymentStatus.OVERDUE else PaymentStatus.PENDING
            } else {
                PaymentStatus.PAID
            }
            
            val newPaidAmount = if (newStatus == PaymentStatus.PAID) milestone.amount else 0.0
            paymentRepository.updateMilestonePayment(milestone.id, newPaidAmount, newStatus)
        }
    }
}
