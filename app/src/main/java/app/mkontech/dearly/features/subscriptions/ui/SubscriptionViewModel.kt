package app.mkontech.dearly.features.subscriptions.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.core.domain.model.Service
import app.mkontech.dearly.core.domain.model.Subscription
import app.mkontech.dearly.features.subscriptions.domain.SubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val repository: SubscriptionRepository
) : ViewModel() {

    val services: StateFlow<List<Service>> = repository.getAllServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<Subscription>> = repository.getAllSubscriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addService(name: String, description: String?, monthlyRate: Double) {
        viewModelScope.launch {
            repository.addService(Service(name = name, description = description, monthlyRate = monthlyRate))
        }
    }

    fun subscribeClient(clientId: Int, service: Service, startDate: Long) {
        viewModelScope.launch {
            repository.subscribeClient(
                Subscription(
                    clientId = clientId,
                    serviceId = service.id,
                    amount = service.monthlyRate,
                    startDate = startDate,
                    nextBillingDate = startDate,
                    isActive = true
                )
            )
        }
    }
}
