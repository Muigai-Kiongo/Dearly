package tech.mkon.dearly.features.clients.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.navigation.AddEditClientRoute
import tech.mkon.dearly.features.clients.domain.ClientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddEditClientViewModel @Inject constructor(
    private val repository: ClientRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val navArgs = savedStateHandle.toRoute<AddEditClientRoute>()
    
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var notes by mutableStateOf("")
    var isSaved by mutableStateOf(false)
    var isEditMode by mutableStateOf(false)

    init {
        navArgs.clientId?.let { id ->
            isEditMode = true
            viewModelScope.launch {
                repository.getClientById(id)?.let { client ->
                    name = client.name
                    email = client.email ?: ""
                    phone = client.contactPhone ?: ""
                    notes = client.notes ?: ""
                }
            }
        }
    }

    fun saveClient() {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addClient(
                Client(
                    id = navArgs.clientId ?: 0, 
                    name = name, 
                    email = email.ifBlank { null },
                    contactPhone = phone.ifBlank { null },
                    notes = notes.ifBlank { null }
                )
            )
            isSaved = true
        }
    }
}
